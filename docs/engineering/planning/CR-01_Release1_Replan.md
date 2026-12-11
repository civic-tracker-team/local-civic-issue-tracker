# CR-01 Release 1 re-plan

Change agreed November 18, 2026. Recorded at closeout on December 9, 2026. Kazim Yigit Ablay prepared the change with AI assistance. Michael Avila agreed to the re-plan message. This record preserves that agreement and distinguishes it from later design choices and delivery results.

## Reason for the change

The November 18 assessment found that T09 search, T10 frontend and routing, and T11 coordinator had missed their November 14 windows. T12's review package had missed November 16. T07 had not started. T06 had established model feasibility, but its reviewed reference examples were unfinished. The assessment concerned a usable integrated slice. Michael's sample frontend merged on November 18 in [PR #5](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/5). It did not complete the public read path.

The planning estimate allowed about 35 team hours before the December 1 release candidate, based on about 10 hours per week per member. Thanksgiving reduced the available buffer. These were capacity estimates, not recorded effort or proof that the remaining work fitted. The team reduced the first delivery to one bounded, traceable slice instead of treating every remaining SRS feature as deliverable in that window. The original [SPMP](../spmp/LocalCivicIssueTracker_Group_2_SPMP.pdf), Table 6, and the retained November 18 re-plan supply the schedule comparison and estimate.

## Agreement and authority

Kazim proposed a fixed range of consecutive meetings, around one month, processed end to end and published with source passages and original records. He proposed the deferred list, the new task leads and PostgreSQL full-text search. Michael replied "okay by me" to the whole message on November 18, 2026, as Kazim reported. The retained Discord message and the dated agreement note in the re-plan are the evidence for this agreement. This document does not claim an independently retrieved Discord transcript.

The reply settled the scope, task leads and search storage. It also authorized Kazim to write the change request and the SRS and ADR updates. It did not independently settle the exact meeting range, whether deterministic statements fulfilled FR-06, the recovery rule in OQ-04, numerical targets in OQ-07, or who would edit the SPMP. Later decisions address those items where recorded. Michael remains the SPMP maintainer. The closeout arrangement allows Kazim to draft its update for Michael's review.

## Selected slice and deferred work

Table 1. Release allocation agreed for the first delivery. The table records intended scope, not a claim that each requirement passed verification. The IDs retain their meanings in [SRS v2.0](../srs/LocalCivicIssueTracker_SRS_v2.0.pdf).

| Area | Included in Release 1 | Deferred or excluded from this delivery |
| --- | --- | --- |
| Records | Maintainer-triggered discovery, acquisition, retained originals, native extraction and OCR, agenda-only inputs and cancellation evidence. FR-01, FR-11, FR-12, FR-18, FR-19, FR-42. | Scheduled discovery under FR-10 and FR-47. |
| Findings and issues | Save validated meeting findings and evidence, expose an analyze operation, create issues and attempt continuity through prior-issue context. FR-03, FR-09, FR-21, FR-24, FR-41, FR-46. | Merge, split and aliases under OQ-05. Conditional categories under FR-39 and FR-40. |
| Views | Build meeting overviews, issue timelines and ordered statements from saved findings without a second model call. Preserve date role, precision and uncertainty. FR-04, FR-05, FR-06, FR-22, FR-23, FR-29 to FR-32, FR-38. | Model-written narrative summaries. FR-06 remained an interpretation to record, rather than a requirement silently rewritten. |
| Coordinator | One maintainer-started bounded run. Prepare its selected inputs, analyze whole meetings in date order, halt on failure and publish only a completed run. FR-13 to FR-16, FR-20, FR-33 to FR-35. | Scheduled orchestration, FR-17's suppression of fresh analysis for unchanged completed inputs, FR-25 re-analysis and FR-26 to FR-28 correction and conflict handling. |
| Search | Keyword search over published issues, records and meetings, selectable result types and coverage disclosure. FR-02, FR-36, FR-37, FR-43, FR-44. | Ranking tuning, synonyms and semantic search. |
| Public pages | Read-only meeting, issue and record pages, exact source passages and originals, official video links when available, inferred labels and the caution that a link may be incorrect. FR-07, FR-08, FR-22, FR-23, FR-45. | Accounts and a maintainer interface. Maintainers continue to use APIs and commands. |
| Data and evaluation | One fixed range of consecutive council meetings. A small reviewed development reference set and raw quality measures were planned for T16. | The full collection from 2023 onward and large-scale evaluation. |

The change plan also traces persistence to DR-07 to DR-10, public routing to NFR-02 and NFR-03, and coordinator control to NFR-12. These obligations remain in scope. OQ-05 concerns the deferred issue lifecycle, OQ-06 concerns reprocessing, and OQ-08 receives the release allocation. The change does not supply OQ-07's missing quality targets.

FR-17 concerns avoiding fresh analysis for unchanged inputs. It is distinct from scheduled discovery under FR-10 and FR-47. The re-plan deferred that fuller change-detection behaviour as well.

The requirement wording and IDs remain unchanged. Deferral changes release allocation, including any binding requirement allocated outside this slice. FR-02, FR-04 and FR-05 stay in the delivery. The change does not remove the SRS's evidence, uncertainty, security or retained-data obligations. The planned reference work remained necessary to assess semantic correctness even after automated validation passed.

## Leads, search and later design decisions

T07 moved from Michael to Kazim because persistence and the analyze operation built directly on Kazim's T06 work and blocked T11 and T14. Kazim also led T11 and T14. Michael led T08, T09 and T10, and retained the T16 lead. Both members continued review and documentation work.

The team selected PostgreSQL full-text search instead of adding a separate search engine. Michael later specified the publication-specific index, owner-API reads and accent-insensitive matching in [ADR-0052](../adr/ADR-0052-search-index-per-publication.md). That later record supplies the detailed tradeoffs. It should not be read as if all of those details had been agreed on November 18.

The change plan identified persistence, continuity, deterministic views, coordinator control and public reads as the affected design work. The resulting records are [ADR-0048](../adr/ADR-0048-analysis-persistence-and-operation.md), [ADR-0049](../adr/ADR-0049-issue-continuity-prior-context.md), [ADR-0050](../adr/ADR-0050-meeting-overview-assembly-in-routes.md), [ADR-0051](../adr/ADR-0051-coordinator-run-control.md), [ADR-0052](../adr/ADR-0052-search-index-per-publication.md) and [ADR-0053](../adr/ADR-0053-public-page-routes-in-analysis.md). ADR-0050 ultimately records moving agenda assembly and unavailable outcomes to the public routes. It is not the broader deterministic-summary ADR first suggested in the change plan. The recovery rule in ADR-0051 and the document-selection choices in [ADR-0054](../adr/ADR-0054-select-analysis-documents-before-preparation.md) were later decisions.

## Contingencies and retained obligations

The re-plan set November 24 as a checkpoint. If the slice slipped, the fallback order was to replace the coordinator with a documented maintainer script, reduce search to records-only keyword search, then shrink the meeting range. The script would retain single-run execution, date order and stopping on failure. It would cut durable admission and resume. The records-only fallback would retain the type filter and cut issue search.

The team would never cut evidence links, the distinction between source-stated and inferred links, the warning that inferred links may be incorrect, or the rule that unknown information stays unknown. These conditions limited the fallback choices. They were not a claim that automated checks could establish source support.

## Effect on design, verification, effort and delivery

The design changed toward saved findings, deterministic views and one publication manifest. Services kept their own data ownership. Removing a second summary-generation call reduced model work and a separate source-validation problem, but ordered statements still needed a recorded FR-06 interpretation and a support check.

Verification was to cover the implemented slice with automated tests, recorded review, a real bounded run and a restore check. T06's missing reference examples moved into T16 preparation. The planned raw precision, recall and evidence-support measures could not be replaced by a green build. The [verification summary](../verification/VERIFICATION_SUMMARY.md) records which checks were actually completed and which remain absent.

The new schedule put persistence on November 20 to 22, coordinator work on November 22 to 24, the integrated run on November 24 to 25, reference review and corrections on November 28 to 29, and release-candidate preparation on November 30 to December 1. These were revised planning windows. The team did not record actual person-hours, so closeout cannot establish that work stayed within the 35-hour forecast.

## What happened afterwards

T14 ran on November 29 to 30, later than the revised window. The coordinator completed the run and published it on November 30. The manifest covers January 15 to February 18, 2026, with ten listings, six analyzed and four explicitly skipped. The durable coordinator worked, so the maintainer-script contingency was not needed. Search shipped for all three result types in [PR #9](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/9). Public pages and live frontend integration, T10, merged on December 7 in [PR #12](https://github.com/civic-tracker-team/local-civic-issue-tracker/pull/12), after the December 1 candidate target.

Cross-meeting continuity did not work. None of the 26 published issues continued an earlier issue. Kazim authorized publication without those links under the T07 fallback, recorded in [ADR-0049](../adr/ADR-0049-issue-continuity-prior-context.md). That later operational decision did not prove FR-03 or FR-04 complete. The separate linking experiments produced no published fixes.

The T16 reviewed reference set and its quality measures were not done. Michael's December 7 end-to-end check supplies functional and timing evidence, attributed in the verification summary. It does not substitute for reviewed reference queries or semantic accuracy measures. The release-candidate date therefore remains a target with an incomplete integrated public path at that date, rather than a retrospectively claimed full delivery.

## Sources and provenance

The private planning evidence is the November 18 re-plan, its Discord message and its change plan. The dated agreement note records Kazim's report of Michael's reply. The original SPMP and SRS linked above remain the submitted baselines. The run log and published manifest supply the actual run dates and scope. The implementing PRs supply merge dates, converted to Pacific time. The December 9 closeout decisions supply the present documentation arrangement.

Codex drafted this retrospective record from those sources at Kazim's direction. It has not changed the original SRS or SPMP, and this draft is not a new claim of Michael's approval of the closeout documents.
