# Public pages and search

Owner: Michael Avila, drafted by Codex for review

Figure 9. Public reads use exact manifests; search answers from one complete index.

Page assembly reads analysis revisions locally and other owners over HTTP. A cached publication can answer without repeating those owner reads. Search does not accept a publication pin; it returns its current indexed publication and the browser adopts that ID for related pages. The index can lag the coordinator pointer while a rebuild is pending. Before first publication, pages return `NO_PUBLICATION`; before the first index, search returns `NO_PUBLISHED_INDEX`.

```mermaid
sequenceDiagram
    actor B as Browser
    participant V as Vite API proxy
    participant A as Analysis public pages
    participant C as Coordinator
    participant R as Records
    participant S as Search
    participant I as Search schema
    Note over S,I: Background indexing, separate from a public query
    S->>C: GET /internal/v1/publications/current
    C-->>S: Manifest P, exact revisions, versions and preparations
    S->>A: Internal read of each pinned analysis revision
    S->>R: Read pinned meetings, versions and selected prepared text
    S->>S: Check manifest membership, retained-only records use title/context
    S->>I: Transaction writes complete index P and moves current_index
    Note over B,R: Public page, cold publication cache
    B->>V: GET /api/v1/issues/id, optional publication=P
    V->>A: Forward page GET
    A->>C: Read current manifest, or /publications/P when pinned
    C-->>A: Manifest P
    A->>A: Read exact local revisions, not issue current state
    A->>R: Read only listed meetings and pinned document versions
    A->>A: Validate evidence versions and pinned preparations, assemble pages for P
    alt Requested object is in P
      A-->>B: Page with publicationId=P, through proxy
      B->>B: Keep P for related page reads
    else Requested object is outside P
      A-->>B: 404 NOT_PUBLISHED, through proxy
    end
    Note over B,I: Search may still serve an older complete index Q
    B->>V: GET /api/v1/search?q=... and types
    V->>S: Forward search GET, no publication parameter
    S->>I: Read current_index and results in one repeatable-read snapshot
    I-->>S: Hits, totals and indexed publication Q
    S-->>B: Results with collection.publicationId=Q, through proxy
    B->>B: Set page pin to Q
    B->>V: Read collection/issues/meetings with publication=Q
    V->>A: Forward pinned companion reads
    A-->>B: Related pages from Q, through proxy
```

[PNG](images/LocalCivicIssueTracker_public_read_sequence_v1.0_2026-12-09.png) | [SVG](public-read-sequence.svg) | [Explanation and sources](README.md#public-read-sequence)
