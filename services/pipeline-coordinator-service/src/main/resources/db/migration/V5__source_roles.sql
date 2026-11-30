-- Coordinator V5 (unit C2): retained-only originals beside pins, and source roles in manifests.
-- Existing rows were all prepared and pinned, so they backfill as ANALYSIS_INPUT.

ALTER TABLE coordinator.run_input
  ADD COLUMN role text NOT NULL DEFAULT 'ANALYSIS_INPUT'
    CHECK (role IN ('ANALYSIS_INPUT','RETAINED_ONLY')),
  ALTER COLUMN preparation_id DROP NOT NULL,
  ALTER COLUMN profile_fingerprint DROP NOT NULL,
  ADD CONSTRAINT run_input_role_preparation
    CHECK ((role = 'ANALYSIS_INPUT') = (preparation_id IS NOT NULL)
       AND (role = 'ANALYSIS_INPUT') = (profile_fingerprint IS NOT NULL));
ALTER TABLE coordinator.run_input ALTER COLUMN role DROP DEFAULT;
-- input_order is now the original's position in Records' originals list across both roles;
-- the existing UNIQUE (run_id, ordinal, input_order) still holds.

ALTER TABLE coordinator.publication_source
  ADD COLUMN role text NOT NULL DEFAULT 'ANALYSIS_INPUT'
    CHECK (role IN ('ANALYSIS_INPUT','RETAINED_ONLY'));
ALTER TABLE coordinator.publication_source ALTER COLUMN role DROP DEFAULT;
-- Amended 2026-11-28 (PLAN D4): the pinned preparation per source, for search and T10.
ALTER TABLE coordinator.publication_source ADD COLUMN preparation_id uuid;
-- Overlap rejection and the manifest's duplicate-meeting check mean one published run pins each
-- meeting version. Stop rather than guess if existing data breaks that.
DO $$
BEGIN
  IF EXISTS (
    SELECT 1
    FROM coordinator.publication published
    JOIN coordinator.run_meeting origin ON origin.run_id=published.run_id
    JOIN coordinator.run_input input ON input.run_id=origin.run_id AND input.ordinal=origin.ordinal
    WHERE input.role='ANALYSIS_INPUT'
    GROUP BY origin.meeting_id,input.version_id
    HAVING count(DISTINCT published.run_id) > 1
  ) THEN
    RAISE EXCEPTION 'A meeting version is pinned by more than one published run';
  END IF;
END $$;
-- Follow the meeting back to the published run that originally pinned this version.
UPDATE coordinator.publication_source target
SET preparation_id = (
  SELECT input.preparation_id
  FROM coordinator.publication published
  JOIN coordinator.publication_meeting meeting ON meeting.publication_id=published.id
  JOIN coordinator.run_meeting origin ON origin.run_id=published.run_id AND origin.meeting_id=meeting.meeting_id
  JOIN coordinator.run_input input ON input.run_id=origin.run_id AND input.ordinal=origin.ordinal
  WHERE meeting.meeting_id=target.meeting_id AND input.version_id=target.version_id
    AND input.role='ANALYSIS_INPUT'
  ORDER BY published.published_at,published.id,input.input_order LIMIT 1
);
ALTER TABLE coordinator.publication_source ADD CONSTRAINT publication_source_role_preparation
  CHECK ((role = 'ANALYSIS_INPUT') = (preparation_id IS NOT NULL));
-- PK stays (publication_id, meeting_id, version_id): one role per version; a version both pinned
-- and retained under another item is written once as ANALYSIS_INPUT.

-- Cut-first candidate: the selection a meeting was processed under, for T10 explanations.
ALTER TABLE coordinator.publication_meeting
  ADD COLUMN document_selection text
    CHECK (document_selection IN ('AGENDA_MINUTES','AGENDA_MINUTES_ITEM_FIRST_DOCUMENTS'));
