# 10 - NoSQL Internals: LSM Tree

## Source

- Page title: [SST-2028] NoSQL Internals - LSM Tree
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20NoSQL%20Internals%20-%20LSM%20Tree.html>
- Date accessed: 2026-06-21

## Topics Taught

- SQL storage behavior.
- Pages, indexes, and write-ahead logging.
- NoSQL flexible records.
- Append-oriented writes.
- WAL, MemTable, SSTables, and compaction.
- Duplicate keys across SSTables.

## Core Concepts

- SQL databases maintain table/index structures with durability support such as WAL.
- WAL helps recover after crashes and keep structures consistent.
- Some NoSQL storage engines use append-only writes because values can vary in size.
- LSM-style engines write to WAL and memory first, flush sorted tables later, and compact old data.
- Multiple SSTables can contain older versions of the same key until compaction resolves them.

## Examples Used In Class

- Updating SQL rows and indexes safely.
- Explaining why direct in-place update is difficult for flexible NoSQL values.
- WAL plus MemTable plus SSTable write path.
- Compaction using merge-sort-like behavior.

## Relevance To This Assignment

- Must explain: only if asked why production key-value stores are write-optimized.
- Compatible implementation detail: SQLite WAL mode supports local durability.
- Useful production extension: LSM-backed stores for write-heavy frequency updates.
- Not relevant to this assignment: implementing an LSM tree.

## Consequences For Our Java Project

- Keep SQLite WAL mode.
- Do not build database internals.
- Use this page only to explain why production systems may choose specialized write-optimized databases.
- Runtime batch writer should use normal JDBC transactions, not custom SSTables.

## Viva Questions And Concise Answers

Q: Why is WAL useful?

A: It records changes so the database can recover to a consistent state after a crash.

Q: Does the assignment require implementing LSM trees?

A: No. LSM is background knowledge for storage choices, not a feature requirement.

Q: How does this relate to typeahead?

A: Search logging is write-heavy at scale, so production systems may use write-optimized storage. The local project can use SQLite.
