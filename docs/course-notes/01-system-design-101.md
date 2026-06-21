# 01 - System Design 101

## Source

- Page title: [SST-2028] HLD 1 - System Design 101
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20HLD%201%20-%20System%20Design%20101.html>
- Date accessed: 2026-06-21

## Topics Taught

- What high-level design is.
- Why scale changes system design choices.
- Functional and non-functional requirements.
- Estimating traffic, storage, and resources.
- Vertical scaling versus horizontal scaling.
- Load balancers, stateless app servers, and storage bottlenecks.

## Core Concepts

- HLD starts by clarifying requirements before choosing technologies.
- Systems need different designs at different scales.
- Horizontal scaling usually requires routing, stateless services, and careful shared-state design.
- Non-functional requirements such as latency, availability, consistency, and throughput shape architecture.
- Capacity estimates are not exact predictions; they are a way to expose bottlenecks and justify decisions.

## Examples Used In Class

- Scaling a service beyond a single machine.
- Estimating server and storage needs.
- Introducing load balancers when one application server is insufficient.
- Distinguishing application scaling from database/storage scaling.

## Relevance To This Assignment

- Must implement: a locally runnable system with APIs, data, UI, and measured performance.
- Must explain: why the local system is smaller than a production search typeahead system.
- Compatible implementation detail: Java/Spring Boot and SQLite as local choices.
- Useful production extension: horizontal app scaling, separate distributed cache, and sharded data stores.
- Not relevant to this assignment: full internet-scale infrastructure.

## Consequences For Our Java Project

- Keep the local implementation simple and runnable.
- Add metrics and documentation so NFRs are demonstrated, not just asserted.
- Explain production scale separately from local assignment scale.
- Do not add Kubernetes or real distributed infrastructure just to sound scalable.

## Viva Questions And Concise Answers

Q: Why is this an HLD problem if the app is local?

A: The local app demonstrates the HLD concepts: prefix reads, cache routing, eventual consistency, batching, and metrics. The final report explains how those ideas scale in production.

Q: What are the main NFRs for typeahead?

A: Low latency, high read throughput, acceptable staleness, reliable count updates, and observable cache/write behavior.

Q: Why not build a production-scale cluster?

A: The assignment asks for a local runnable implementation and explanation. Logical cache nodes and metrics demonstrate the concepts without unnecessary infrastructure.
