# Search schema

Figure 6. Final migration model of the search schema.

PK and FK markers describe database constraints, including composite keys. Relationship labels list referencing columns followed by the referenced columns. UUIDs that name another service's data are values, not cross-schema foreign keys. The SVG and PNG panels repeat parent key boxes as references; every table has one full definition. Column selections omit most audit fields and large payloads, as described in README.md.

```mermaid
erDiagram
    index_build {
        uuid id PK
        uuid publication_id
        text coverage_json
        text record_types_json
        integer untexted_versions
    }
    current_index {
        integer id PK
        uuid build_id FK
    }
    entry {
        uuid id PK
        uuid build_id FK
        text kind
        uuid target_id
        uuid version_id
        integer part
        text label
        text context
        text body
        tsvector document
    }
    index_build |o--o| current_index : "build_id to id"
    index_build ||--o{ entry : "build_id to id"
```

[PNG](images/LocalCivicIssueTracker_erd_search_v1.0_2026-12-09.png) | [SVG](erd-search.svg) | [Explanation and sources](README.md#search-erd)
