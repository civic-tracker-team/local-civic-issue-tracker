# ADR-0054: Select analysis documents before preparation

- **Status:** Accepted
- **Date:** 2026-11-24
- **Accepted:** 2026-11-29
- **Decider:** Kazim Yigit Ablay
- **Related requirements:** FR-03, FR-09, FR-13 to FR-16, FR-33 to FR-35; C-16
- **Related decisions:** ADR-0034, ADR-0036, ADR-0040, ADR-0048, ADR-0049, ADR-0051

## Context

Release 1's full run covers council meetings from January 15 to February 18, 2026. A regular meeting's compiled packet is far larger than the model can read in one call. Meeting 1385's packet is 1,470 pages and about 2.7 million native characters. The model context is 196,608 tokens, and meeting 1403 used 59,568 prompt tokens for 90,808 selected characters.

Most of a packet is contracts, bids, check registers and legal exhibits. Each item's staff report is about 5% of it.

Before this change, Records prepared every original it acquired. Preparing whole packets would mean thousands of OCR pages per meeting for text the model can't use. The coordinator's pin join and analysis's input check both assumed that preparation covers every original.

## Decision

**A run chooses one document selection, and Records applies it before preparation.**
- `AGENDA_MINUTES` keeps the meeting documents whose portal template is Agenda or Minutes.
- `AGENDA_MINUTES_ITEM_FIRST_DOCUMENTS` also keeps the first attachment of each agenda item, chosen by position. The rule does not classify its contents.
- Records still acquires and keeps every original, including the compiled Packet and the HTML Packet. It doesn't prepare them.

**The selection is a named rule on Records' preparation command.** Records evaluates it once, where it freezes the operation's input list. The coordinator forwards the run's value and never evaluates it.
- Replays and replacements compare the value.
- A command without it prepares every original, as before.

**Records' frozen preparation list is the authority for completeness.**
- The coordinator pins the prepared originals and lists the others as retained-only.
- Analysis checks the pins against the preparation list. It no longer compares them with every original.
- A mismatch fails with the deterministic code `INPUT_MISMATCH`.

**Manifest sources carry a role.**
- `ANALYSIS_INPUT` means the version was prepared and pinned for analysis. A skipped meeting may not finish analysis. `RETAINED_ONLY` means Records kept the version but excluded it from analysis input.
- Both are members of the publication under ADR-0051. Evidence must cite an `ANALYSIS_INPUT` version.
- An `ANALYSIS_INPUT` source also names its pinned `preparationId`, and a `RETAINED_ONLY` source has none. Readers use exactly that preparation's text. A later run can seal another preparation of the same version, so a reader that picks one from Records could show text this publication never analyzed. Kazim added this on November 28, 2026, after PR #9 asked for it.

**Empty selections.** If nothing is selected:
- a meeting with cancellation evidence is CANCELLED
- any other meeting halts the run with `NO_SELECTED_INPUTS`, for a maintainer to skip or abandon

**No profile or pipeline revision.**
- The selection decides which sealed revisions an operation uses. It doesn't change how any revision is produced.
- The same version, artifact and profile still give the same units, segments and locators, and the fingerprint is unchanged.
- That's why a fallback run with the smaller selection reuses the sealed Agenda and Minutes preparations without OCR. A test checks this.

## Alternatives considered

- **The coordinator sends an explicit list of documents.** This puts portal knowledge in the coordinator. It also exposes Records' acquisition order and makes Records check a list it can't judge.
- **A filter in the preparation profile.** It changes the fingerprint, so switching selections would redo all OCR.
- **Filtering after a full preparation.** It still OCRs the whole packet and still fails on oversized exhibits.
- **Selecting at acquisition.** It would stop Records from keeping every original.
- **Choosing an item's staff report by title.** It wrongly keeps old draft minutes and proclamation texts filed under an item.
- **Splitting a meeting into several model calls.** It keeps every document but needs a new storage and contract design. It's deferred.

## Consequences

- **Positive:**
  - Smaller selections reduce prompt size and OCR work. Each meeting still needs a capacity check.
  - Switching to the smaller selection reuses earlier preparation work.
  - Public pages can show which kept documents analysis read.
- **Negative:**
  - Findings no longer draw on exhibits, contracts, bids or presentations.
  - Meeting 1403 loses its 68-page presentation, so its published findings differ from the T06 trials.
  - The positional rule depends on the portal listing each item's report first.
  - The manifest's `sources` now includes versions analysis never read.
- **Follow-ups:**
  - splitting meetings into several model calls, so every document can be analyzed
  - a per-meeting size estimate before analysis

## AI assistance and provenance

Claude ran a design arena (three candidate designs and a cross-judge) and drafted this record from the synthesis. Kazim chose the two selections, the fallback order and keeping every original on November 24, 2026.

Codex copied the draft into the shared engineering set and clarified source-role meaning and capacity limits against the implementation. The decision date and Proposed status were left unchanged at that point. Verification is recorded separately.

Status updated to Accepted at closeout on December 9, 2026, dated to the implementing PR's merge.
