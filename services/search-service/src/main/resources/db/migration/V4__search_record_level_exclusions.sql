-- Combines a target's indexed parts into one tsvector, so excluded words ("-word") are checked
-- across a whole record, not only on the part that matched. tsvector_concat is strict, so the
-- first part becomes the initial state.
CREATE AGGREGATE search.tsvector_agg(tsvector) (
  SFUNC = pg_catalog.tsvector_concat,
  STYPE = tsvector
);
