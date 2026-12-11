# Analysis schema

Figure 4. Final migration model of the analysis schema.

PK and FK markers describe database constraints, including composite keys. Relationship labels list referencing columns followed by the referenced columns. UUIDs that name another service's data are values, not cross-schema foreign keys. The SVG and PNG panels repeat parent key boxes as references; every table has one full definition. Column selections omit most audit fields and large payloads, as described in README.md.

```mermaid
erDiagram
    analysis_operation {
        uuid id PK
        uuid revision_id FK
        text state
        varchar command_sha256
        uuid attempt_id
        uuid blocked_attempt_id
    }
    operation_slot {
        integer id PK
        uuid operation_id FK
        uuid attempt_id
        uuid worker_id
    }
    meeting_analysis {
        uuid id PK
        uuid operation_id FK
        text origin
        uuid meeting_id
        date meeting_date
        text contract_revision
        varchar profile_fingerprint
        varchar input_sha256
        varchar candidates_sha256
        text artifact_key
    }
    analysis_issue {
        uuid id PK
        uuid first_revision_id FK
        text first_label
    }
    prior_context {
        uuid id PK
        uuid revision_id FK
        uuid issue_id FK
        integer ordinal
        text prior_label
        date reviewed_through
        varchar snapshot_sha256
    }
    issue_mention {
        uuid id PK
        uuid revision_id FK
        uuid issue_id FK
        text prior_label FK
        integer ordinal
        text local_label
        text name
    }
    development {
        uuid id PK
        uuid revision_id FK
        integer ordinal
        text local_label
        text description
        text kind
        text status
    }
    development_date {
        uuid id PK
        uuid development_id FK
        integer ordinal
        text role
        text precision
        text start
        text end
        boolean approximate
    }
    evidence_span {
        uuid id PK
        uuid revision_id FK
        text local_label
        uuid document_id
        uuid version_id
        uuid preparation_id
        uuid segment_id
        integer start
        integer end
        integer unit_ordinal
        integer segment_ordinal
        text locator_json
    }
    association {
        uuid id PK
        uuid revision_id FK
        uuid issue_id FK
        uuid development_id FK
        integer ordinal
        text basis
    }
    development_evidence {
        uuid id PK
        uuid revision_id FK
        uuid development_id FK
        uuid evidence_id FK
        integer ordinal
    }
    association_evidence {
        uuid id PK
        uuid revision_id FK
        uuid association_id FK
        uuid evidence_id FK
        integer ordinal
    }
    meeting_analysis |o--o| analysis_operation : "revision_id to id"
    analysis_operation |o--o| operation_slot : "operation_id to id"
    analysis_operation |o--o| meeting_analysis : "operation_id to id"
    meeting_analysis ||--o{ analysis_issue : "first_revision_id to id"
    meeting_analysis ||--o{ prior_context : "revision_id to id"
    analysis_issue ||--o{ prior_context : "issue_id to id"
    meeting_analysis ||--o{ issue_mention : "revision_id to id"
    analysis_issue ||--o{ issue_mention : "issue_id to id"
    prior_context |o--o{ issue_mention : "revision_id, prior_label to revision_id, prior_label"
    meeting_analysis ||--o{ development : "revision_id to id"
    development ||--o{ development_date : "development_id to id"
    meeting_analysis ||--o{ evidence_span : "revision_id to id"
    meeting_analysis ||--o{ association : "revision_id to id"
    analysis_issue ||--o{ association : "issue_id to id"
    development ||--o{ association : "revision_id, development_id to revision_id, id"
    meeting_analysis ||--o{ development_evidence : "revision_id to id"
    development ||--o{ development_evidence : "revision_id, development_id to revision_id, id"
    evidence_span ||--o{ development_evidence : "revision_id, evidence_id to revision_id, id"
    meeting_analysis ||--o{ association_evidence : "revision_id to id"
    association ||--o{ association_evidence : "revision_id, association_id to revision_id, id"
    evidence_span ||--o{ association_evidence : "revision_id, evidence_id to revision_id, id"
```

[PNG](images/LocalCivicIssueTracker_erd_analysis_v1.0_2026-12-09.png) | [SVG](erd-analysis.svg) | [Explanation and sources](README.md#analysis-erd)
