# Course Notes Audit

Date accessed: 2026-06-21

This folder contains a read-only audit of the HLD course notes against the current Java/Spring Boot Search Typeahead project. The production code, frontend, database files, generated CSV files, Maven configuration, and root README were not changed for this audit.

## Website Access

- Index URL: <https://hld-notes.vercel.app/index.html>
- Final host used: `hld-notes.vercel.app`
- Internal pages discovered from the index: 12
- Internal pages successfully read: 12
- Internal pages failed: 0
- External links were not followed.
- Raw HTML copies were not stored in the repository.

## Pages Inspected

| # | Title | URL | Status | Heading count |
|---|---|---|---|---:|
| 1 | [SST-2028] HLD 1 - System Design 101 | <https://hld-notes.vercel.app/[SST-2028]%20HLD%201%20-%20System%20Design%20101.html> | Read | 44 |
| 2 | [SST-2028] Load Balancing & Consistent Hashing | <https://hld-notes.vercel.app/[SST-2028]%20Load%20Balancing%20&%20Consistent%20Hashing.html> | Read | 35 |
| 3 | [SST-2028] CAP-PACELC | <https://hld-notes.vercel.app/[SST-2028]%20CAP-PACELC.html> | Read | 47 |
| 4 | [SST-2028] Intro to Caching | <https://hld-notes.vercel.app/[SST-2028]%20Intro%20to%20Caching.html> | Read | 25 |
| 5 | [SST-2028] - Caching 2 | <https://hld-notes.vercel.app/[SST-2028]%20-%20Caching%202.html> | Read | 28 |
| 6 | [SST-2028] Caching Case Studies | <https://hld-notes.vercel.app/[SST-2028]%20Caching%20Case%20Studies.html> | Read | 63 |
| 7 | [SST-2028] Case Study: Google Search Typeahead | <https://hld-notes.vercel.app/[SST-2028]%20Case%20Study_%20Google%20Search%20Typeahead.html> | Read | 43 |
| 8 | [SST-2028] Case Study: Typeahead -2 | <https://hld-notes.vercel.app/[SST-2028]%20Case%20Study_%20Typeahead%20-2.html> | Read | 41 |
| 9 | [SST-2028] Sql vs NoSql + Sharding Key | <https://hld-notes.vercel.app/[SST-2028]%20Sql%20vs%20NoSql%20%2B%20Sharding%20Key.html> | Read | 81 |
| 10 | [SST-2028] NoSQL Internals - LSM Tree | <https://hld-notes.vercel.app/[SST-2028]%20NoSQL%20Internals%20-%20LSM%20Tree.html> | Read | 32 |
| 11 | [SST-2028] NoSQL Internals - LSM Tree + Bloom Filter + Sparse Index | <https://hld-notes.vercel.app/[SST-2028]%20NoSQL%20Internals%20-%20LSM%20Tree%20%2B%20Bloom%20Filter%20%2B%20Sparse%20Index.html> | Read | 14 |
| 12 | [SST-2028] HLD101 Assignment: Search Typeahead | <https://hld-notes.vercel.app/[SST-2028]%20HLD101%20Assignment_%20Search%20Typeahead.html> | Read | 16 |

The index did not currently expose separate internal pages for master-slave replication, messaging applications, or types of NoSQL databases, so those topics were not invented or imported from elsewhere.

## Files In This Folder

- `assignment-requirements.md`: exact assignment requirements extracted from the assignment page, conversation constraints, and current repo state.
- `current-code-audit.md`: audit of the implemented Java, database, normalization, dataset, and test foundation.
- `architecture-review.md`: review of the planned architecture against the course concepts.
- `implementation-mapping.md`: requirement-to-concept-to-code mapping table.
- `implementation-delta.md`: recommended keep/modify/remove plan and the exact next coding phase.
- `01-*.md` through `12-*.md`: one summary per internal course-note page.

## Highest-Signal Conclusions

- Java and Spring Boot do not conflict with the notes. Python appears only as a classroom/demo language, not as an assignment mandate.
- SQLite through direct JDBC is acceptable for this local assignment if the report explains that production-scale typeahead would use a distributed store or key-value/prefix-suggestion layer.
- The existing `queries` table, unique `normalized_query`, `total_count`, prefix index, and normalization foundation are aligned with the assignment.
- The current synthetic dataset proves the 100,000+ row pipeline, but final submission still needs a real open-source dataset source or a clear accepted dataset explanation.
- The typeahead notes discuss tries first, then reframe the optimized trie as prefix-to-top-k storage/cache. A trie is not required.
- A local indexed SQL prefix lookup is acceptable for the first Java implementation phase, but it should be explained as a local substitute for the production prefix-to-suggestions store.
- The exact next coding phase should be: implement the basic suggestion repository and `GET /suggest`.
