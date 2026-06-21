package com.hld.typeahead.search;

import com.hld.typeahead.normalization.NormalizedQuery;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Component;

@Component
public class SearchEventBuffer {

    private final ReentrantLock lock = new ReentrantLock();
    private Map<String, PendingSearchUpdate> pendingUpdates = new LinkedHashMap<>();
    private long pendingEventCount;

    public BufferAddResult add(NormalizedQuery query) {
        lock.lock();
        try {
            PendingSearchUpdate existing = pendingUpdates.get(query.normalizedQuery());
            if (existing == null) {
                pendingUpdates.put(
                        query.normalizedQuery(),
                        new PendingSearchUpdate(query.displayQuery(), query.normalizedQuery(), 1)
                );
            } else {
                pendingUpdates.put(query.normalizedQuery(), existing.addIncrement(1));
            }
            pendingEventCount = Math.addExact(pendingEventCount, 1);
            return new BufferAddResult(pendingEventCount, pendingUpdates.size());
        } finally {
            lock.unlock();
        }
    }

    public BatchSnapshot swapSnapshot() {
        lock.lock();
        try {
            BatchSnapshot snapshot = new BatchSnapshot(pendingUpdates, pendingEventCount);
            pendingUpdates = new LinkedHashMap<>();
            pendingEventCount = 0;
            return snapshot;
        } finally {
            lock.unlock();
        }
    }

    public void mergeBack(BatchSnapshot failedSnapshot) {
        if (failedSnapshot.isEmpty()) {
            return;
        }

        lock.lock();
        try {
            for (PendingSearchUpdate failedUpdate : failedSnapshot.updates()) {
                PendingSearchUpdate activeUpdate = pendingUpdates.get(failedUpdate.normalizedQuery());
                if (activeUpdate == null) {
                    pendingUpdates.put(failedUpdate.normalizedQuery(), failedUpdate);
                } else {
                    pendingUpdates.put(
                            failedUpdate.normalizedQuery(),
                            failedUpdate.mergeLater(activeUpdate)
                    );
                }
            }
            pendingEventCount = Math.addExact(pendingEventCount, failedSnapshot.totalEventCount());
        } finally {
            lock.unlock();
        }
    }

    public BufferState snapshotState() {
        lock.lock();
        try {
            return new BufferState(pendingEventCount, pendingUpdates.size());
        } finally {
            lock.unlock();
        }
    }

    public boolean isEmpty() {
        return snapshotState().pendingEventCount() == 0;
    }
}
