# Coordinator schema

Figure 5. Final migration model of the coordinator schema.

PK and FK markers describe database constraints, including composite keys. Relationship labels list referencing columns followed by the referenced columns. UUIDs that name another service's data are values, not cross-schema foreign keys. The SVG and PNG panels repeat parent key boxes as references; every table has one full definition. Column selections omit most audit fields and large payloads, as described in README.md.

```mermaid
erDiagram
    publication {
        uuid id PK
        uuid previous_id FK
        uuid run_id FK
        timestamptz published_at
    }
    publication_range {
        uuid publication_id PK, FK
        date range_from PK
        date range_to
    }
    publication_meeting {
        uuid publication_id PK, FK
        uuid meeting_id PK
        text disposition
        uuid revision_id
        text document_selection
        text skip_reason
    }
    publication_source {
        uuid publication_id PK, FK
        uuid meeting_id PK, FK
        uuid version_id PK
        uuid document_id
        text role
        uuid preparation_id
    }
    current_publication {
        integer id PK
        uuid publication_id FK
    }
    run {
        uuid id PK
        uuid base_publication_id FK
        text state
        date range_from
        date range_to
        text document_selection
        text declared_skips
        integer halt_id
        text halt_code
    }
    run_slot {
        integer id PK
        uuid run_id FK
    }
    run_meeting {
        uuid run_id PK, FK
        integer ordinal PK
        uuid meeting_id
        date meeting_date
        text progress
        uuid revision_id
        text skip_reason
    }
    run_input {
        uuid run_id PK, FK
        integer ordinal PK, FK
        uuid acquisition_item_id PK
        integer input_order
        uuid document_id
        uuid version_id
        uuid preparation_id
        varchar profile_fingerprint
        text role
    }
    run_event {
        uuid id PK
        uuid run_id FK
        text kind
        integer halt_id
        integer meeting_ordinal
        text maintainer
    }
    publication |o--o{ publication : "previous_id to id"
    run ||--o| publication : "run_id to id"
    publication ||--o{ publication_range : "publication_id to id"
    publication ||--o{ publication_meeting : "publication_id to id"
    publication_meeting ||--o{ publication_source : "publication_id, meeting_id to publication_id, meeting_id"
    publication |o--o| current_publication : "publication_id to id"
    publication |o--o{ run : "base_publication_id to id"
    run |o--o| run_slot : "run_id to id"
    run ||--o{ run_meeting : "run_id to id"
    run_meeting ||--o{ run_input : "run_id, ordinal to run_id, ordinal"
    run ||--o{ run_event : "run_id to id"
```

[PNG](images/LocalCivicIssueTracker_erd_coordinator_v1.0_2026-12-09.png) | [SVG](erd-coordinator.svg) | [Explanation and sources](README.md#coordinator-erd)
