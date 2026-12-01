-- Match words regardless of accents, so "reunion" finds "Reunión" and "Reunión" finds "reunion".
-- The bootstrap installs the unaccent extension in this schema; this configuration strips
-- accents before English stemming. Existing rows are re-derived when the column is re-added.
CREATE TEXT SEARCH CONFIGURATION search.english_unaccent (COPY = pg_catalog.english);
ALTER TEXT SEARCH CONFIGURATION search.english_unaccent
  ALTER MAPPING FOR hword, hword_part, word WITH search.unaccent, english_stem;

ALTER TABLE search.entry DROP COLUMN document;
ALTER TABLE search.entry ADD COLUMN document tsvector GENERATED ALWAYS AS (
  setweight(to_tsvector('search.english_unaccent', label), 'A')
    || setweight(to_tsvector('search.english_unaccent', context), 'B')
    || setweight(to_tsvector('search.english_unaccent', body), 'C')
) STORED;
CREATE INDEX entry_document ON search.entry USING gin (document);
