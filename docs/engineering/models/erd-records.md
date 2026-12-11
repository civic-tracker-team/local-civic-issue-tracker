# Records schema

Figure 3. Final migration model of the records schema.

PK and FK markers describe database constraints, including composite keys. Relationship labels list referencing columns followed by the referenced columns. UUIDs that name another service's data are values, not cross-schema foreign keys. The SVG and PNG panels repeat parent key boxes as references; every table has one full definition. Column selections omit most audit fields and large payloads, as described in README.md.

```mermaid
erDiagram
    source_meeting {
        uuid id PK
        text portal
        text official_id
        date local_date
        text committee_id
        text cancellation_evidence
        text video_url
    }
    agenda_item {
        uuid id PK
        uuid meeting_id FK
        text official_id
        text label
    }
    source_document {
        uuid id PK, FK
        uuid meeting_id FK
        uuid current_version_id FK
        timestamptz current_observed_at
    }
    document_context {
        uuid id PK
        uuid document_id FK
        uuid meeting_id FK
        uuid item_id FK
        text template_id
        text output_type
        text language
    }
    file_artifact {
        uuid id PK
        text storage_key
        text original_filename
    }
    original_version {
        uuid id PK
        uuid document_id FK
        uuid artifact_id FK
        varchar sha256
        bigint byte_length
    }
    source_alias {
        uuid id PK
        uuid document_id FK
        uuid meeting_id FK
        text family
        text value
        boolean primary_reference
    }
    source_observation {
        uuid id PK
        uuid document_id FK
        uuid version_id FK
        uuid context_id FK
        text source_url
        text source_identifier
        timestamptz observed_at
    }
    record_operation {
        uuid id PK
        uuid replaces_id FK
        uuid blocked_execution_id FK
        uuid preparing_version_id FK
        text kind
        text state
        uuid attempt_id
        uuid worker_id
        text error_code
    }
    operation_slot {
        integer id PK
        uuid operation_id FK
        uuid attempt_id
        uuid worker_id
    }
    operation_event {
        uuid id PK
        uuid operation_id FK
        text state
        uuid attempt_id
        uuid worker_id
    }
    operation_capture {
        uuid id PK
        uuid operation_id FK
        text source_url
        text sha256
        text storage_key
    }
    discovered_meeting {
        uuid id PK
        uuid operation_id FK
        uuid meeting_id FK
        integer ordinal
    }
    acquisition_item {
        uuid id PK
        uuid operation_id FK
        uuid document_id FK
        uuid artifact_id FK
        uuid observation_id FK
        uuid current_version_id FK
        uuid version_id FK
        integer ordinal
        varchar target_key
        text sha256
        bigint byte_length
    }
    operation_note {
        uuid operation_id PK, FK
        text code PK
    }
    portal_request_gate {
        text host PK
        timestamptz next_allowed_at
    }
    prepared_content {
        uuid id PK
        uuid artifact_id FK
        uuid document_id FK
        uuid version_id FK
        varchar input_sha256
        varchar profile_fingerprint
        integer unit_count
        timestamptz sealed_at
    }
    preparation_entry {
        uuid id PK
        uuid operation_id FK
        uuid acquisition_item_id FK
        uuid preparation_id FK
        integer ordinal
    }
    prepared_unit {
        uuid id PK
        uuid preparation_id FK
        integer ordinal
        text disposition
        text notes_json
    }
    prepared_segment {
        uuid id PK
        uuid unit_id FK
        integer ordinal
        text text_value
        text method
        text locator_json
        boolean selected
    }
    preparation_ocr {
        uuid id PK
        uuid operation_id FK
        uuid preparation_id FK
        uuid attempt_id
        integer unit_ordinal
        integer image_ordinal
        text image_key
        text state
    }
    source_meeting ||--o{ agenda_item : "meeting_id to id"
    source_meeting ||--o{ source_document : "meeting_id to id"
    original_version |o--o| source_document : "id, current_version_id to document_id, id"
    source_document ||--o{ document_context : "document_id to id"
    source_meeting ||--o{ document_context : "meeting_id to id"
    agenda_item |o--o{ document_context : "item_id to id"
    agenda_item |o--o{ document_context : "item_id, meeting_id to id, meeting_id"
    source_document ||--o{ original_version : "document_id to id"
    file_artifact ||--o{ original_version : "artifact_id to id"
    source_document ||--o{ source_alias : "document_id to id"
    source_meeting ||--o{ source_alias : "meeting_id to id"
    source_document ||--o{ source_observation : "document_id to id"
    original_version ||--o{ source_observation : "version_id to id"
    original_version ||--o{ source_observation : "document_id, version_id to document_id, id"
    document_context |o--o{ source_observation : "document_id, context_id to document_id, id"
    record_operation |o--o{ record_operation : "replaces_id to id"
    preparation_ocr |o--o{ record_operation : "blocked_execution_id to id"
    original_version |o--o{ record_operation : "preparing_version_id to id"
    record_operation |o--o| operation_slot : "operation_id to id"
    record_operation ||--o{ operation_event : "operation_id to id"
    record_operation ||--o{ operation_capture : "operation_id to id"
    record_operation ||--o{ discovered_meeting : "operation_id to id"
    source_meeting ||--o{ discovered_meeting : "meeting_id to id"
    record_operation ||--o{ acquisition_item : "operation_id to id"
    source_document |o--o{ acquisition_item : "document_id to id"
    file_artifact |o--o{ acquisition_item : "artifact_id to id"
    source_observation |o--o{ acquisition_item : "observation_id to id"
    original_version |o--o{ acquisition_item : "current_version_id to id"
    original_version |o--o{ acquisition_item : "document_id, version_id to document_id, id"
    record_operation ||--o{ operation_note : "operation_id to id"
    file_artifact ||--o{ prepared_content : "artifact_id to id"
    original_version ||--o{ prepared_content : "document_id, version_id to document_id, id"
    original_version ||--o{ prepared_content : "version_id, artifact_id to id, artifact_id"
    record_operation ||--o{ preparation_entry : "operation_id to id"
    acquisition_item ||--o{ preparation_entry : "acquisition_item_id to id"
    prepared_content |o--o{ preparation_entry : "preparation_id to id"
    prepared_content ||--o{ prepared_unit : "preparation_id to id"
    prepared_unit ||--o{ prepared_segment : "unit_id to id"
    record_operation ||--o{ preparation_ocr : "operation_id to id"
    prepared_content ||--o{ preparation_ocr : "preparation_id to id"
```

[PNG](images/LocalCivicIssueTracker_erd_records_v1.0_2026-12-09.png) | [SVG](erd-records.svg) | [Explanation and sources](README.md#records-erd)
