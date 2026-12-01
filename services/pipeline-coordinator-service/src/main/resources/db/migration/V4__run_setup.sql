-- Coordinator V4 (unit C1): run-frozen document selection and declared skips.
-- Pre-T14 runs keep NULL selection (they prepare every original) and an empty skip list.
-- Runtime grants are table-level in V2, so new columns need no extra GRANT.

ALTER TABLE coordinator.run
  ADD COLUMN document_selection text
    CHECK (document_selection IN ('AGENDA_MINUTES','AGENDA_MINUTES_ITEM_FIRST_DOCUMENTS')),
  ADD COLUMN declared_skips text NOT NULL DEFAULT '[]'
    CHECK (jsonb_typeof(declared_skips::jsonb) = 'array');
-- Admission requires document_selection for new runs (application rule, 400
-- DOCUMENT_SELECTION_REQUIRED); NULL is reserved for runs admitted before this migration.

-- One SKIPPED event per declared meeting names the meeting it applies to.
-- Halt-based skips may also set it from halt_ordinal.
ALTER TABLE coordinator.run_event
  ADD COLUMN meeting_ordinal integer CHECK (meeting_ordinal >= 0);
