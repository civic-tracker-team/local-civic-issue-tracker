# Iterations and backlog

Closeout record, December 9, 2026. This page separates the original plan, the November 18 re-plan and the implementation evidence. PR dates below are merge dates in Pacific time, not estimates of when coding ended. A merged increment does not establish that every original task acceptance condition passed.

## Milestones

Table 1. Planned milestones and the evidence available at closeout. Document dates identify their baselines. They do not by themselves prove a portal upload or an acceptance decision.

| Milestone | Date | Recorded result and source |
| --- | --- | --- |
| SRS v0.2 | October 5, 2026 | Date and revision row in the [submitted v0.2 PDF](../srs/LocalCivicIssueTracker_SRS_v0.2_2026-10-05.pdf). Michael owns its v0.2 revision row; Kazim prepared the initial draft. |
| PDR | October 13, 2026, scheduled | The [PDR deck](LocalCivicIssueTracker_PDR_Deck_2026-10-13.pptx) is dated October 13, 2026. The retained PDR preparation record identifies this scheduled in-person date and an October 12 file deadline. The planning handoff notes a conflicting earlier tentative calendar and retained peer feedback. Actual presentation date and acceptance are not independently established here. |
| SRS v1.0 | October 30, 2026 | [v1.0 cover and revision history](../srs/LocalCivicIssueTracker_SRS_v1.0.pdf). |
| SRS v2.0 | November 1, 2026 | [v2.0 cover and revision history](../srs/LocalCivicIssueTracker_SRS_v2.0.pdf). Its repository swap merged November 8 in [PR #1](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/1). |
| SPMP submission baseline | November 4, 2026 | [SPMP](../spmp/LocalCivicIssueTracker_Group_2_SPMP.pdf), jointly reviewed date. The closeout plan identifies it as the submitted baseline; no portal receipt was inspected. |
| Release 1 re-plan | November 18, 2026 | Michael's "okay by me" reply to the whole message, as reported by Kazim. [CR-01](CR-01_Release1_Replan.md). |
| CDR | November 19, 2026 | Date in the retained CDR plan, handout and deck records. This does not establish a separate T13 cross-team inspection result. |
| Release candidate target | December 1, 2026 | Re-plan milestone. The pipeline publication existed November 30 and search merged December 1. The live public path merged December 7. Do not treat the whole candidate as complete by the target. |
| Final presentation | December 8, 2026 | Recorded team Zoom slot and checked deck. This page does not assert a grade or a measured live-demo result. |
| Final submission | December 10, 2026 | Course deadline recorded in the closeout plan. Still future at this page's date. |

## Task backlog

Table 2. T01 to T19 against their original planned windows. Task names, windows and original leads come from the SPMP preparation task register, not reconstructed estimates. The owner column shows the agreed reassignment where one occurred. "Completion not recorded" describes an evidence gap, not a claim that nobody did the work.

| ID | Task | Owner at closeout | Original planned window | Actual completion or latest evidenced checkpoint | Status | PRs and evidence |
| --- | --- | --- | --- | --- | --- | --- |
| T01 | Scope and remaining decisions | Both | 2026-11-03 to 2026-11-04 | 2026-11-04 joint SPMP review; 2026-11-18 scope re-plan; remaining decisions recorded later. | Initial scope revised. Not every open question closed. | SPMP; CR-01; later ADRs |
| T02 | Build and runtime verification | Kazim | 2026-11-03 to 2026-11-04 | 2026-11-08 runnable-service and persistence baseline, [`56ed2ae`](https://github.com/civic-tracker-team/local-civic-issue-tracker/commit/56ed2ae). | Baseline implemented and checked. | Direct baseline commit; CI added by [PR #4](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/4) |
| T03 | Contracts and data design | Kazim | 2026-11-05 to 2026-11-06 | 2026-11-08 Records baseline; contracts extended through later owner-service increments. | Initial design established. Later changes recorded in ADRs. | [`56ed2ae`](https://github.com/civic-tracker-team/local-civic-issue-tracker/commit/56ed2ae); [PR #7](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/7), [PR #8](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/8), [PR #9](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/9), [PR #12](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/12) |
| T04 | Record acquisition and storage | Kazim | 2026-11-07 to 2026-11-10 | 2026-11-13 live acquisition, [`e56a1d7`](https://github.com/civic-tracker-team/local-civic-issue-tracker/commit/e56a1d7); reviewed with T05. | Manual acquisition delivered. Scheduled discovery deferred. | [PR #2](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/2) |
| T05 | Native extraction and OCR | Kazim | 2026-11-11 to 2026-11-12 | 2026-11-13 native extraction and OCR increment merged. | Delivered for the selected inputs. Later ambiguous-page setting added in T14. | [PR #2](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/2); [PR #10](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/10) |
| T06 | Model feasibility and reference examples | Kazim | 2026-11-13 to 2026-11-15 | 2026-11-18 feasibility evaluator merged. | Partly complete. Reviewed reference examples and semantic quality acceptance not completed. | [PR #3](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/3) |
| T07 | Evidence and issue connections | Kazim, reassigned from Michael on 2026-11-18 | 2026-11-16 to 2026-11-18 | 2026-11-24 persistence and operation merged; continuity result recorded 2026-11-30. | Persistence delivered. Cross-meeting linking failed in the published run. | [PR #7](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/7); [PR #11](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/11) |
| T08 | Summaries, meeting overviews and issue histories | Michael | 2026-11-19 to 2026-11-21 | 2026-11-29 saved-finding views merged. Agenda assembly and unavailable outcomes shipped with T10 on 2026-12-07. | Views delivered. Histories remain limited by failed continuity and deferred narratives. | [PR #6](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/6); [PR #12](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/12) |
| T09 | Search implementation | Michael | 2026-11-07 to 2026-11-14 | 2026-12-01 search merged. | Keyword search delivered. Reference-query evaluation not completed. | [PR #9](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/9) |
| T10 | Frontend and API routing | Michael | 2026-11-07 to 2026-11-14 | 2026-11-18 sample frontend merged; 2026-12-07 live public pages and routing merged. | Implemented, with recorded defects and no frontend CI gate. | [PR #5](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/5); [PR #12](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/12) |
| T11 | Coordinator controls | Kazim | 2026-11-07 to 2026-11-14 | 2026-11-28 bounded coordinator merged. | Delivered for the bounded manual-run path. Later selection and pinning changes in T14. | [PR #8](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/8); [PR #10](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/10) |
| T12 | Cross-team review package | Michael | 2026-11-15 to 2026-11-16 | No separate completed cross-team setup-and-review package found in the retained records. | Completion not recorded. Do not infer completion from the CDR deck. | No task-specific PR identified |
| T13 | Cross-team engineering review | Both | 2026-11-17 to 2026-11-19 | 2026-11-19 CDR milestone recorded. No separate cross-team findings record found. | Cross-team review completion not established. | No task-specific PR identified |
| T14 | Full run and publication integration | Kazim | 2026-11-22 to 2026-11-23 | 2026-11-29 run setup merged; real run 2026-11-29 to 2026-11-30; published 2026-11-30 after [PR #11](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/11). | Bounded pipeline published. Full public integration followed in December; continuity failed. | [PR #10](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/10); [PR #11](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/11) |
| T15 | Review corrections and candidate assessment | Michael lead, both members on their fixes | 2026-11-24 to 2026-11-25 | Review corrections span the implementation PRs, through 2026-12-07. | Corrections recorded. No separate whole-candidate acceptance record found; known defects remain. | [PR #2](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/2), [PR #3](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/3), [PR #7](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/7), [PR #8](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/8), [PR #9](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/9), [PR #10](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/10), [PR #11](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/11), [PR #12](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/12) |
| T16 | Integrated verification and evaluation | Michael lead, Kazim supports | 2026-11-26 to 2026-11-29 | 2026-12-07 end-to-end check and timing measurements reported by Michael. | Partly complete. No reviewed reference set, V-02 search-quality result or semantic accuracy measures. | [PR #9](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/9); [PR #12](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/12); verification summary |
| T17 | Final release and restoration | Kazim, Michael repeats restore and demo path | 2026-11-30 to 2026-12-01 | 2026-11-30 publication and export checkpoint; restore result has no completion timestamp. Michael reports a repeated restore on 2026-12-07. | Restore evidence exists. Final report, final documentation tag and release remain closeout work. | Run and restore records; verification summary |
| T18 | Retrospective and defense preparation | Both | 2026-12-02 to 2026-12-06 | 2026-12-07 checked deck and notes; presentation slot 2026-12-08. | Preparation recorded. No measured rehearsal, oral-defense result or completed retrospective established here. | Retained presentation comparison and check records |
| T19 | Engineering documentation and coordination | Both; Michael maintains SPMP, Kazim leads design | 2026-11-03 to 2026-12-06 | 2026-11-04 joint SPMP review; SRS v2.0 repository update 2026-11-08; closeout drafting 2026-12-09. | Continuing through final submission. New closeout documents still require member review. | [PR #1](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/1); documentation in implementation PRs |

The register originally assigned T07 to Michael. The [November 18 change](CR-01_Release1_Replan.md) moved it to Kazim and retained Michael as T08, T09, T10 and T16 lead. T12 and T13 remain visible because neither an implementation PR nor a CDR presentation proves that another team reproduced the setup and returned findings.

The proposed replacement windows were November 20 to 22 for T07, November 22 to 24 for T11, November 24 to 25 for T14, November 28 to 29 for reference evaluation and corrections, and November 30 to December 1 for candidate preparation. T14 and T10 slipped beyond that plan. Original task-hour fields were unfilled, and actual person-hours were not tracked. Neither table is an earned-effort calculation.

## Definition of Done at closeout

The team practised the following checks during the later implementation increments. This page writes them down at closeout. It does not claim they existed as one approved checklist at project start.

- The owner authorizes the Git actions, including commits, pushes and PR creation. An instruction to implement does not authorize those actions.
- The change has a PR into `main`, with the implemented behaviour and limitations described for the reviewer.
- The Java CI gate passes. [ADR-0041](../adr/ADR-0041-ci-verification-gate.md) records that it uses the same isolated-database verification script as local development. OCR, frontend and private-data replays need separate evidence because the workflow does not run them.
- The other member reviews the change, or the PR retains a recorded review with its scope and limits. A posted AI-assisted review is not automatically a human approval.
- The change has appropriate automated tests. Each confirmed defect receives a regression test, with failing evidence captured before the fix where that workflow was used.
- The owner updates affected developer guides and ADRs, and records known defects or unfinished verification instead of presenting them as passed.

Early baseline work used direct commits before the PR and CI process matured. [PR #1](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/1) changed documents and has no recorded review in the saved PR metadata. Some reviews have COMMENTED rather than APPROVED status. Those historical limits remain part of the evidence. The [verification summary](../verification/VERIFICATION_SUMMARY.md) distinguishes member review, automated review and test results.

## Iteration summary

### Requirements and preliminary design

The October SRS revisions refined the distinction between issues, developments and evidence. They also kept uncertainty, source versions and unresolved choices visible. The PDR feedback supported the planning and OCR direction and suggested local-model candidates. It did not establish model quality or require a production model choice. The submitted SRS revision history and retained PDR feedback are the evidence for this stage.

### Records foundation and preparation

The November baseline established runnable services, records persistence and bounded reads. Live discovery and acquisition followed, then native extraction and OCR preparation in [PR #2](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/2). The task moved from a service scaffold to retained originals and immutable prepared-text references. [ADR-0036](../adr/ADR-0036-prepared-content-revisions.md) explains why a new extraction produces a new sealed text version rather than replacing earlier cited text.

### Feasibility, review and the re-plan

The T06 evaluator exercised whole-meeting input and host-resolved evidence. Tests and source reading found different kinds of failure. Passing structural checks did not establish that the model had made a supported claim. [PR #3](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/3) delivered the feasibility tool, while [PR #4](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/4) added the Java CI gate. The November 18 re-plan reduced the delivery scope after schedule slippage and reassigned T07 so that persistence and coordination could proceed together.

### Saved findings, bounded runs and publication

T07 saved revisions through a durable operation. T11 drove preparation and chronological analysis with recorded recovery. T14 added document selection and exact preparation pins, then the real run forced the cross-section evidence change in [PR #11](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/11). The November 30 publication demonstrates the bounded pipeline. It also exposes the main product limitation, because the model did not continue issues across meetings. [ADR-0049](../adr/ADR-0049-issue-continuity-prior-context.md) records that result without claiming the probes fixed it.

### Public integration and closeout

Michael's search and public-page increments read one publication through owner APIs. Reviews corrected accent matching, page navigation and month filtering before their merges. His December 7 end-to-end check supplies attributed read, restore and timing evidence. The checked presentation materials and this dossier organize the results and remaining work. They do not supply the missing T16 reference evaluation or create a release tag after the fact.

## Evidence and ownership

The original SPMP task register supplies the backlog labels, leads and dates. The retained November 18 planning records supply the replacement windows. Saved GitHub metadata supplies PR dates and authors, and the run and restore records supply operational checkpoints. Private stand-ups remain private and were not copied into this page. The [AI engineering log](../ai-provenance/AI_ENGINEERING_LOG.md) records the assistance and corrections behind these increments.

Codex prepared this closeout account for Kazim. Michael's reported end-to-end results remain attributed to him. The new page does not approve either member's unfinished release or documentation work.
