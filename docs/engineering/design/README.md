# Design documents

| Document | Contents |
|---|---|
| [System overview](DESIGN_OVERVIEW.md) | Services, processing and issue histories |
| [Records identity](RECORDS_IDENTITY.md) | Source matching, observations and versions |
| [Processing and publication](T03_DESIGN.md) | Operations, recovery, historical replay and public views |
| [Record acquisition](T04_DESIGN.md) | PrimeGov discovery and original retrieval |
| [Record preparation](T05_DESIGN.md) | Native extraction, OCR and saved text |
| [Model evaluation](T06_DESIGN.md) | Whole-meeting trials, candidate validation and reviewed metrics |
| [Finding views](T08_DESIGN.md) | Issue timelines, meeting developments and source passages from saved findings |

## Implemented increments

The following records and guides describe the later increments. Historical replay and semantic quality remain subject to their stated limits.

- T07 analysis persistence uses [ADR-0048](../adr/ADR-0048-analysis-persistence-and-operation.md) and [ADR-0049](../adr/ADR-0049-issue-continuity-prior-context.md); see [analysis operations](../../development/ANALYSIS_OPERATIONS.md).
- T09 search uses [ADR-0052](../adr/ADR-0052-search-index-per-publication.md); see the [search guide](../../development/SEARCH.md).
- T10 public pages use [ADR-0050](../adr/ADR-0050-meeting-overview-assembly-in-routes.md) and [ADR-0053](../adr/ADR-0053-public-page-routes-in-analysis.md); see [public page reads](../../development/PUBLIC_READS.md). ADR-0050 still awaits Michael's acceptance confirmation.
- T11 run control uses [ADR-0051](../adr/ADR-0051-coordinator-run-control.md); see [coordinator runs](../../development/COORDINATOR_RUNS.md).
- T14 run setup uses [ADR-0054](../adr/ADR-0054-select-analysis-documents-before-preparation.md), [ADR-0055](../adr/ADR-0055-ambiguous-pages-full-page-ocr.md) and [ADR-0056](../adr/ADR-0056-cross-section-evidence-ranges.md); see [Records preparation](../../development/RECORDS_PREPARATION.md), [analysis operations](../../development/ANALYSIS_OPERATIONS.md) and [coordinator runs](../../development/COORDINATOR_RUNS.md).
