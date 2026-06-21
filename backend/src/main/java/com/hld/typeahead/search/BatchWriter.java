package com.hld.typeahead.search;

import com.hld.typeahead.config.AppProperties;
import com.hld.typeahead.normalization.NormalizedQuery;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class BatchWriter implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(BatchWriter.class);
    private static final long SHUTDOWN_WAIT_SECONDS = 5;

    private final AppProperties.Batch batchProperties;
    private final SearchEventBuffer buffer;
    private final SearchBatchRepository repository;
    private final List<BatchFlushListener> listeners;
    private final Clock clock;
    private final ReentrantLock flushLock = new ReentrantLock();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean asyncFlushQueuedOrRunning = new AtomicBoolean(false);
    private final AtomicLong acceptedEvents = new AtomicLong();
    private final AtomicLong flushAttempts = new AtomicLong();
    private final AtomicLong successfulFlushes = new AtomicLong();
    private final AtomicLong failedFlushes = new AtomicLong();
    private final AtomicLong persistedEvents = new AtomicLong();
    private final AtomicLong aggregatedDatabaseUpdates = new AtomicLong();
    private final AtomicReference<Instant> lastSuccessfulFlushTime = new AtomicReference<>();
    private final AtomicReference<Instant> lastFailedFlushTime = new AtomicReference<>();
    private final AtomicReference<String> lastErrorMessage = new AtomicReference<>();

    private volatile ScheduledExecutorService executor;

    @Autowired
    public BatchWriter(
            AppProperties appProperties,
            SearchEventBuffer buffer,
            SearchBatchRepository repository,
            List<BatchFlushListener> listeners,
            Clock clock
    ) {
        this(appProperties.batch(), buffer, repository, listeners, clock);
    }

    public BatchWriter(
            AppProperties.Batch batchProperties,
            SearchEventBuffer buffer,
            SearchBatchRepository repository,
            List<BatchFlushListener> listeners,
            Clock clock
    ) {
        this.batchProperties = batchProperties;
        this.buffer = buffer;
        this.repository = repository;
        this.listeners = List.copyOf(listeners);
        this.clock = clock;
    }

    public SearchAcceptanceResult accept(NormalizedQuery query) {
        BufferAddResult addResult = buffer.add(query);
        acceptedEvents.incrementAndGet();

        if (addResult.pendingEventCount() >= batchProperties.size()) {
            requestAsyncFlush(FlushReason.SIZE);
        }

        return new SearchAcceptanceResult(addResult.pendingEventCount(), addResult.uniqueBufferedQueries());
    }

    public BatchFlushResult flushNow() {
        return flushNow(FlushReason.MANUAL);
    }

    public BatchFlushResult flushNow(FlushReason reason) {
        return executeFlush(reason);
    }

    public BatchWriterStats stats() {
        BufferState state = buffer.snapshotState();
        long persisted = persistedEvents.get();
        long aggregated = aggregatedDatabaseUpdates.get();
        long writesAvoided = Math.max(0, persisted - aggregated);
        return new BatchWriterStats(
                isRunning(),
                acceptedEvents.get(),
                state.pendingEventCount(),
                state.uniqueBufferedQueries(),
                flushAttempts.get(),
                successfulFlushes.get(),
                failedFlushes.get(),
                persisted,
                aggregated,
                writesAvoided,
                BatchFlushResult.percent(writesAvoided, persisted),
                lastSuccessfulFlushTime.get(),
                lastFailedFlushTime.get(),
                lastErrorMessage.get()
        );
    }

    @Override
    public void start() {
        if (!batchProperties.enabled() || !running.compareAndSet(false, true)) {
            return;
        }

        ScheduledThreadPoolExecutor scheduledExecutor = new ScheduledThreadPoolExecutor(
                1,
                threadFactory()
        );
        scheduledExecutor.setRemoveOnCancelPolicy(true);
        executor = scheduledExecutor;
        scheduledExecutor.scheduleAtFixedRate(
                () -> requestAsyncFlush(FlushReason.INTERVAL),
                batchProperties.flushIntervalSeconds(),
                batchProperties.flushIntervalSeconds(),
                TimeUnit.SECONDS
        );
    }

    @Override
    public void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }

        ScheduledExecutorService currentExecutor = executor;
        if (currentExecutor != null) {
            currentExecutor.shutdown();
        }
        asyncFlushQueuedOrRunning.set(false);
        executeFlush(FlushReason.SHUTDOWN);
        awaitExecutor(currentExecutor);
        executor = null;
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }

    private void requestAsyncFlush(FlushReason reason) {
        ScheduledExecutorService currentExecutor = executor;
        if (!running.get() || currentExecutor == null) {
            return;
        }
        if (!asyncFlushQueuedOrRunning.compareAndSet(false, true)) {
            return;
        }

        try {
            currentExecutor.execute(() -> {
                try {
                    BatchFlushResult result = executeFlush(reason);
                    if (!result.success()) {
                        log.warn("Search batch flush failed for reason {}: {}", reason.apiValue(), result.failureMessage());
                    }
                } catch (RuntimeException ex) {
                    log.error("Unexpected search batch flush failure.", ex);
                } finally {
                    asyncFlushQueuedOrRunning.set(false);
                    if (running.get() && buffer.snapshotState().pendingEventCount() >= batchProperties.size()) {
                        requestAsyncFlush(FlushReason.SIZE);
                    }
                }
            });
        } catch (RejectedExecutionException ex) {
            asyncFlushQueuedOrRunning.set(false);
            log.warn("Search batch flush request was rejected.", ex);
        }
    }

    private BatchFlushResult executeFlush(FlushReason reason) {
        flushLock.lock();
        try {
            BatchSnapshot snapshot = buffer.swapSnapshot();
            if (snapshot.isEmpty()) {
                return BatchFlushResult.empty(reason, buffer.snapshotState().pendingEventCount());
            }

            flushAttempts.incrementAndGet();
            try {
                Instant bucketStart = UtcHourBucket.startOfHour(clock.instant());
                BatchPersistenceResult persistenceResult = repository.persist(snapshot, bucketStart);
                successfulFlushes.incrementAndGet();
                persistedEvents.addAndGet(persistenceResult.totalEventsPersisted());
                aggregatedDatabaseUpdates.addAndGet(persistenceResult.uniqueQueryUpdatesPersisted());
                lastSuccessfulFlushTime.set(clock.instant());
                lastErrorMessage.set(null);
                notifyListeners(persistenceResult);
                return BatchFlushResult.success(
                        reason,
                        persistenceResult.totalEventsPersisted(),
                        persistenceResult.uniqueQueryUpdatesPersisted(),
                        buffer.snapshotState().pendingEventCount()
                );
            } catch (SearchPersistenceException ex) {
                buffer.mergeBack(snapshot);
                failedFlushes.incrementAndGet();
                lastFailedFlushTime.set(clock.instant());
                lastErrorMessage.set("Unable to persist search batch.");
                return BatchFlushResult.failure(
                        reason,
                        snapshot.totalEventCount(),
                        snapshot.uniqueQueryCount(),
                        buffer.snapshotState().pendingEventCount(),
                        "Unable to persist search batch."
                );
            }
        } finally {
            flushLock.unlock();
        }
    }

    private void notifyListeners(BatchPersistenceResult result) {
        for (BatchFlushListener listener : listeners) {
            try {
                listener.afterSuccessfulFlush(result);
            } catch (RuntimeException ex) {
                log.warn("Search batch flush listener failed after commit.", ex);
            }
        }
    }

    private ThreadFactory threadFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable, "search-batch-writer");
            thread.setDaemon(false);
            return thread;
        };
    }

    private void awaitExecutor(ScheduledExecutorService currentExecutor) {
        if (currentExecutor == null) {
            return;
        }
        try {
            if (!currentExecutor.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS)) {
                currentExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            currentExecutor.shutdownNow();
        }
    }
}
