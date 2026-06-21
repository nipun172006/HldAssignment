# 09 - SQL Vs NoSQL And Sharding Key

## Source

- Page title: [SST-2028] Sql vs NoSql + Sharding Key
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20Sql%20vs%20NoSql%20%2B%20Sharding%20Key.html>
- Date accessed: 2026-06-21

## Topics Taught

- Relational databases and SQL.
- ACID transactions and schemas.
- NoSQL as "not only SQL".
- When not to jump to NoSQL.
- Horizontal scalability trade-offs.
- Denormalization and specialization.
- Sharding keys and fan-out.
- Sharding-key properties.

## Core Concepts

- SQL is the default choice unless requirements justify another model.
- Relational databases provide strong schemas, rich querying, and ACID behavior.
- NoSQL systems often trade features for horizontal scale and specialized access patterns.
- SQL databases generally need manual sharding for large-scale horizontal partitioning.
- A good sharding key has high cardinality, appears in reads/writes, is stable, and avoids fan-out.
- Changing a sharding key later is expensive.

## Examples Used In Class

- Product listings with many category-specific attributes.
- Slack-style message sharding questions.
- Train/ticket booking sharding-key reasoning.
- Small replicated tables versus sharded high-volume tables.
- Fan-out when a request lacks the shard-routing key.

## Relevance To This Assignment

- Must explain: why SQLite is acceptable locally and what changes in production.
- Must explain: prefix key is a good cache-routing key because every suggestion request has a prefix.
- Compatible implementation detail: normalized query as durable identity in the local database.
- Useful production extension: sharded frequency database or key-value prefix store.
- Not relevant to this assignment: complete NoSQL migration before basic features.

## Consequences For Our Java Project

- Keep SQLite for local development and tests.
- Use normalized query as a stable unique key for counts.
- Use normalized prefix as the cache routing key.
- Avoid fan-out across logical cache nodes by routing through consistent hashing.
- Final docs should not say SQL is wrong; they should state its local role and production limits.

## Viva Questions And Concise Answers

Q: Does the course force NoSQL?

A: No. It says start with relational databases unless scale or access pattern justifies a specialized store.

Q: What is the assignment cache sharding key?

A: The normalized prefix, because every suggestion read has it and it determines the cached result.

Q: Why is SQLite acceptable here?

A: The assignment is local and has 100,000+ rows, which SQLite can handle. Production scale would need distributed storage and cache design.
