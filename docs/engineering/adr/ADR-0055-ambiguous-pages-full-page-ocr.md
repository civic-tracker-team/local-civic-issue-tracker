# ADR-0055: Send ambiguous PDF pages to full-page OCR by profile setting

- **Status:** Accepted
- **Date:** 2026-11-29
- **Accepted:** 2026-11-29
- **Decider:** Kazim Yigit Ablay
- **Related requirements:** FR-12, FR-42, DR-06, NFR-16
- **Related decisions:** ADR-0034, ADR-0035, ADR-0036, ADR-0051, ADR-0054

## Context

ADR-0034 requires a recorded selection for every mixed native and vector page, and for every page where an image overlaps native text. Without one, preparation fails with `PREPARATION_ROUTING_REQUIRED`. Selections are profile routing entries keyed by version and page, so they can only be written once the version IDs are known.

The T06 trials hit this on both meetings they prepared. The 1412 agenda needed 6 entries, and meeting 1403 needed 151 across its PDFs. A trial script ran a probe after acquisition and wrote a full-page OCR entry for each flagged page. Under ADR-0051, the coordinator acquires and prepares a whole run without stopping between the two steps. So a run over council meetings would halt at its first preparation, and every later range would need the same manual pass.

## Decision

A preparation profile may set `ambiguous-pages` to `FULL_PAGE_OCR`. Leaving it out means `FAIL`, the behavior ADR-0034 describes.

With `FULL_PAGE_OCR`, both ambiguous cases are prepared the way an explicit full-page OCR selection is:
- the whole page is rendered and recognized
- the native text is kept as an unselected alternative
- the unit records the note `AMBIGUOUS_PAGE_FULL_OCR`

An explicit routing entry for a page still takes precedence. A profile with the setting has its own fingerprint, so its preparations never reuse ones made without it. A profile without it keeps its current fingerprint. The pipeline revision stays `native-first-4`.

The Release 1 run profile uses `FULL_PAGE_OCR`. That matches the T06 probe's choice to keep the visible content "without assuming graphics are decorative".

## Alternatives considered

- **A manual pre-pass for each run.** Acquire first, probe every PDF, write routing entries, restart Records, then start the run. It needs no code, but it takes hours of manual work per run. It also depends on the portal serving byte-identical PDFs to the run's own acquisition.
- **Native text for ambiguous pages.** This treats vector content and overlapping images as decoration. ADR-0034 rejected guessing that, because outlined text, maps and table values would be lost silently.
- **OCR on every page.** It replaces useful native text on pages with no ambiguity, as ADR-0034 notes.

## Consequences

- **Positive:**
  - Runs prepare without manual routing, including the Release 1 fallback run and later ranges.
  - The choice is recorded in the profile, its fingerprint and each affected unit's note.
- **Negative:**
  - Ambiguous pages get OCR text even where native text would have been exact, for example a page whose only vector content is table rules. Native text stays available as an alternative but isn't selected.
  - OCR time grows with the number of ambiguous pages. OCR throughput at council-meeting scale hasn't been measured.
- **Follow-ups:**
  - Count the `AMBIGUOUS_PAGE_FULL_OCR` notes after the Release 1 run.
  - Compare a sample of those pages with their native text, to see how often native text would have been enough.

## AI assistance and provenance

Claude found the gap while writing the Release 1 runbook, by comparing the coordinator's preparation step with the T06 trial script and `PdfContentExtractor`, and drafted this record. Kazim chose a profile setting over a manual pre-pass on November 29, 2026. No implementation or run result is claimed here.

Status updated to Accepted at closeout on December 9, 2026, dated to the implementing PR's merge.

## References

- ADR-0034: Native content preparation
- ADR-0036: Prepared-content revisions
- ADR-0054: Select analysis documents before preparation
