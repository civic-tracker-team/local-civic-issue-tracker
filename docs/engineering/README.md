# Engineering dossier

This is the CSE 6550 engineering dossier for the Local Civic Issue Tracker. It lists each engineering artifact with its version, owner, status and last update. The [final report](releases/LocalCivicIssueTracker_FinalReport_v1.0.pdf) tells the full story, and these documents are the evidence behind it. Setup and API guides are in [development](../development/README.md).

Statuses use the course labels: Not started, Drafting, In review, Baselined, Revision required, Revised and Superseded. The final release is `v1.0.0`, and its application code is commit `e833415`.

### Product and requirements

| Artifact | Version | Owner | Status | Location | Updated |
| --- | --- | --- | --- | --- | --- |
| SRS, submitted | v0.2 | Michael Avila and Kazim Yigit Ablay | Superseded | [PDF](srs/LocalCivicIssueTracker_SRS_v0.2_2026-10-05.pdf) | 2026-10-05 |
| SRS | v1.0 | Kazim Yigit Ablay | Superseded | [DOCX](srs/LocalCivicIssueTracker_SRS_v1.0.docx), [PDF](srs/LocalCivicIssueTracker_SRS_v1.0.pdf) | 2026-10-30 |
| SRS | v2.0 | Michael Avila | Superseded | [DOCX](srs/LocalCivicIssueTracker_SRS_v2.0.docx), [PDF](srs/LocalCivicIssueTracker_SRS_v2.0.pdf) | 2026-11-01 |
| SRS, final | v2.1 | Kazim Yigit Ablay and Michael Avila | Baselined | [DOCX](srs/LocalCivicIssueTracker_SRS_v2.1_2026-12-09.docx), [PDF](srs/LocalCivicIssueTracker_SRS_v2.1_2026-12-09.pdf) | 2026-12-10 |
| Evidence register | SRS v2.1, section 5.2 | Kazim Yigit Ablay and Michael Avila | Revised | [SRS v2.1 PDF](srs/LocalCivicIssueTracker_SRS_v2.1_2026-12-09.pdf) | 2026-12-09 |
| Project Confirmation Card | None | Team | Not started | Not created. The submitted SRS v0.2 set the first scope baseline | None |
| Prototype and PDR results | PR-01 and PR-02 | Kazim Yigit Ablay and Michael Avila | Superseded | [PDR deck](planning/LocalCivicIssueTracker_PDR_Deck_2026-10-13.pptx). Prototype code is not in this repository | 2026-10-13 |

### Models and architecture

| Artifact | Version | Owner | Status | Location | Updated |
| --- | --- | --- | --- | --- | --- |
| Architecture decisions | ADR-0002 to ADR-0056 | Kazim Yigit Ablay and Michael Avila | Revised | [ADR index](adr/README.md) | 2026-12-10 |
| Design explanations | Release 1 | Kazim Yigit Ablay and Michael Avila | Revised | [Design index](design/README.md), [system overview](design/DESIGN_OVERVIEW.md), [UI design](ui-design/DECISIONS.md) | 2026-12-09 |
| Model guide | v1.0 | Kazim Yigit Ablay | Revised | [Models README](models/README.md) | 2026-12-09 |
| System context | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/context.md), [SVG](models/context.svg), [PNG](models/images/LocalCivicIssueTracker_context_v1.0_2026-12-09.png) | 2026-12-09 |
| Components and deployment | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/components.md), [SVG](models/components.svg), [PNG](models/images/LocalCivicIssueTracker_components_v1.0_2026-12-09.png) | 2026-12-09 |
| Records ERD | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/erd-records.md), [SVG](models/erd-records.svg), [PNG](models/images/LocalCivicIssueTracker_erd_records_v1.0_2026-12-09.png); printable panels [1](models/erd-records-panel-01.svg), [2](models/erd-records-panel-02.svg), [3](models/erd-records-panel-03.svg), [4](models/erd-records-panel-04.svg), [5](models/erd-records-panel-05.svg), [6](models/erd-records-panel-06.svg), [7](models/erd-records-panel-07.svg), [8](models/erd-records-panel-08.svg) | 2026-12-09 |
| Analysis ERD | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/erd-analysis.md), [SVG](models/erd-analysis.svg), [PNG](models/images/LocalCivicIssueTracker_erd_analysis_v1.0_2026-12-09.png); printable panels [1](models/erd-analysis-panel-01.svg), [2](models/erd-analysis-panel-02.svg), [3](models/erd-analysis-panel-03.svg), [4](models/erd-analysis-panel-04.svg), [5](models/erd-analysis-panel-05.svg) | 2026-12-09 |
| Coordinator ERD | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/erd-coordinator.md), [SVG](models/erd-coordinator.svg), [PNG](models/images/LocalCivicIssueTracker_erd_coordinator_v1.0_2026-12-09.png); printable panels [1](models/erd-coordinator-panel-01.svg), [2](models/erd-coordinator-panel-02.svg), [3](models/erd-coordinator-panel-03.svg) | 2026-12-09 |
| Search ERD | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/erd-search.md), [SVG](models/erd-search.svg), [PNG](models/images/LocalCivicIssueTracker_erd_search_v1.0_2026-12-09.png); printable panels [1](models/erd-search-panel-01.svg) | 2026-12-09 |
| Findings model | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/findings-model.md), [SVG](models/findings-model.svg), [PNG](models/images/LocalCivicIssueTracker_findings_model_v1.0_2026-12-09.png) | 2026-12-09 |
| Run sequence | v1.0 | Kazim Yigit Ablay | Revised | [Mermaid](models/run-sequence.md), [SVG](models/run-sequence.svg), [PNG](models/images/LocalCivicIssueTracker_run_sequence_v1.0_2026-12-09.png); printable panels [1](models/run-sequence-panel-01.svg), [2](models/run-sequence-panel-02.svg), [3](models/run-sequence-panel-03.svg), [4](models/run-sequence-panel-04.svg) | 2026-12-09 |
| Public page and search sequence | v1.0 | Michael Avila | Baselined | [Mermaid](models/public-read-sequence.md), [SVG](models/public-read-sequence.svg), [PNG](models/images/LocalCivicIssueTracker_public_read_sequence_v1.0_2026-12-09.png); printable panels [1](models/public-read-sequence-panel-01.svg), [2](models/public-read-sequence-panel-02.svg), [3](models/public-read-sequence-panel-03.svg). Michael reviewed it by approving the closeout pull request | 2026-12-09 |

### Planning and risk

| Artifact | Version | Owner | Status | Location | Updated |
| --- | --- | --- | --- | --- | --- |
| SPMP, submitted | Revision 1 | Michael Avila | Superseded | [PDF](spmp/LocalCivicIssueTracker_Group_2_SPMP.pdf) | 2026-11-04 |
| SPMP, final | Revision 2 | Michael Avila | Baselined | [DOCX](spmp/LocalCivicIssueTracker_SPMP_Rev2_2026-12-09.docx), [PDF](spmp/LocalCivicIssueTracker_SPMP_Rev2_2026-12-09.pdf). Michael reviewed it by approving the closeout pull request | 2026-12-10 |
| Release 1 change request | CR-01 | Kazim Yigit Ablay and Michael Avila | Revised | [CR-01](planning/CR-01_Release1_Replan.md) | 2026-12-09 |
| Iterations, backlog and Definition of Done | T01 to T19 | Kazim Yigit Ablay and Michael Avila | Revised | [Iterations and backlog](planning/ITERATIONS_AND_BACKLOG.md); risks are in SPMP Revision 2 | 2026-12-09 |

### Quality, security and testing

| Artifact | Version | Owner | Status | Location | Updated |
| --- | --- | --- | --- | --- | --- |
| Verification summary and threat analysis | Release 1 | Kazim Yigit Ablay and Michael Avila | Revised | [Verification summary](verification/VERIFICATION_SUMMARY.md) | 2026-12-09 |
| Java CI | ADR-0041 | Kazim Yigit Ablay | Baselined | [Workflow](../../.github/workflows/verify.yml), [CI results](verification/VERIFICATION_SUMMARY.md#ci-evidence) | 2026-12-07 |
| End-to-end check and public-side testing | December 7 | Michael Avila | Baselined | [End-to-end check](verification/RELEASE_1_END_TO_END_CHECK.md), [T16 report](verification/T16_VERIFICATION_REPORT.md) | 2026-12-07 |

### AI engineering and provenance

| Artifact | Version | Owner | Status | Location | Updated |
| --- | --- | --- | --- | --- | --- |
| AI engineering log | Final | Kazim Yigit Ablay and Michael Avila | Revised | [AI engineering log](ai-provenance/AI_ENGINEERING_LOG.md); each ADR also records its AI assistance | 2026-12-10 |

### Release and reflection

| Artifact | Version | Owner | Status | Location | Updated |
| --- | --- | --- | --- | --- | --- |
| Release notes and restore guide | v1.0.0 | Kazim Yigit Ablay | Baselined | [Release notes](releases/RELEASE_NOTES_v1.0.0.md) | 2026-12-10 |
| Published data export | Publication b12426cf | Kazim Yigit Ablay | Baselined | Held by the team, not committed. [Contents and restore](releases/RELEASE_NOTES_v1.0.0.md#team-held-data-export) | 2026-11-30 |
| Final project report and lessons | v1.0 | Kazim Yigit Ablay and Michael Avila | Baselined | [PDF](releases/LocalCivicIssueTracker_FinalReport_v1.0.pdf), [DOCX](releases/LocalCivicIssueTracker_FinalReport_v1.0.docx) | 2026-12-10 |
| Final presentation deck | December 8 | Kazim Yigit Ablay and Michael Avila | Baselined | [PDF](releases/LocalCivicIssueTracker_FinalPresentation.pdf) | 2026-12-08 |
| Demo recording | December 7 | Kazim Yigit Ablay and Michael Avila | Baselined | Held by the team, not committed | 2026-12-07 |

### Traceability

| Artifact | Version | Owner | Status | Location | Updated |
| --- | --- | --- | --- | --- | --- |
| Traceability matrix | Release 1 | Kazim Yigit Ablay | Revised | [Traceability](TRACEABILITY.md), linking each requirement to its design, code, tests and status | 2026-12-10 |

## Course folder layout

The course suggests `docs/01` to `docs/06`. This repository keeps its existing folders so earlier links still work.

| Course area | Location in this repository |
| --- | --- |
| docs/01, product and requirements | [srs/](srs/) |
| docs/02, models and architecture | [models/](models/README.md), [adr/](adr/README.md), [design/](design/README.md) and [ui-design/](ui-design/) |
| docs/03, planning and risk | [planning/](planning/) and [spmp/](spmp/) |
| docs/04, quality, security and testing | [verification/](verification/VERIFICATION_SUMMARY.md) and the [CI workflow](../../.github/workflows/verify.yml) |
| docs/05, AI engineering and provenance | [ai-provenance/](ai-provenance/AI_ENGINEERING_LOG.md) |
| docs/06, release and reflection | [releases/](releases/RELEASE_NOTES_v1.0.0.md) |
| Across the areas | [Traceability matrix](TRACEABILITY.md) |
