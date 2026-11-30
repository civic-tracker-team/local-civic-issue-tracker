# ADR-0056: Accept evidence ranges that cross sections of one document

- **Status:** Proposed
- **Date:** 2026-11-29
- **Decider:** Kazim Yigit Ablay
- **Related requirements:** FR-13 to FR-16, FR-35, DR-06
- **Related decisions:** ADR-0036, ADR-0039, ADR-0040, ADR-0054

## Context

Under ADR-0039, the model cites inclusive line ranges and analysis resolves them into exact prepared spans. Each prepared unit is shown to the model as its own section, and each PDF page is one unit. The frozen `grounded-findings-3` contract (ADR-0040) tells the model that a range must not cross a section boundary, and it rejects a reply containing one with `RANGE_CROSSES_UNITS`.

In minutes, an agenda item often continues past a page break. During the Release 1 run, the model cited such items whole. Replies for two meetings were rejected for this, both in the minutes:
- 1385, January 21, the accessory dwelling unit ordinance
- 1399, February 4, the short-term rental hearing

At seed 1, a retry of 1385 repeated the reply byte for byte. The 1399 reply at seed 2 was not retried. The agenda-and-minutes fallback (ADR-0054) keeps the same minutes, so it doesn't avoid the failure either.

## Decision

A range whose first and last lines belong to the same document resolves to exact segment spans in each section it covers. Each span keeps its exact text, its whole lines and its own unit and segment positions. A range that crosses documents is still rejected, with `RANGE_CROSSES_DOCUMENTS`.

The prompt, the schema and the model's input are unchanged, so every reply that was valid before resolves to the same spans. The contract revision becomes `grounded-findings-4`. Saved `grounded-findings-3` trials still import, because the new rule only accepts more replies than the old one did.

## Alternatives considered

- **Retry with other seeds.** Each failure costs a run restart, and passing one seed says nothing about later meetings.
- **Change the instruction.** That alters every model input, needs new trials, and the model already ignores the current instruction.
- **Make each PDF one section.** It changes preparation units, locators and the contract together, which is too large a change for Release 1.

## Consequences

- **Positive:**
  - Minutes items that continue across a page are kept with their exact text, instead of losing the whole meeting's reply.
  - Model input and earlier valid results are unaffected.
- **Negative:**
  - A cross-page citation includes the page footer and header lines between the two parts, so the evidence carries some boilerplate.
  - The prompt still states the old rule, so the instruction and the acceptance rule now differ.
  - Readers show such evidence as separate passages, one per page.
- **Follow-ups:**
  - Align the instruction wording with the rule when the contract is next revised.
  - Consider leaving out repeated page headers and footers from evidence.

## AI assistance and provenance

Claude traced both rejected replies to page breaks in the minutes during the Release 1 run, using the saved attempt files, and drafted this record. Kazim chose to change the acceptance rule and rerun on November 29, 2026, over trying more seeds or falling back. No implementation or run result is claimed here.

## References

- ADR-0039: Host-resolved model citations
- ADR-0040: Frozen model findings contract
- ADR-0054: Select analysis documents before preparation
