# Release 1 end-to-end check

- **Date run:** 2026-12-07
- **Commit:** `main` at `e833415` (merge of PR #12)
- **Data:** Release 1 export, publication `b12426cf-1757-31dc-9673-a00921a54d7c` (coverage 2026-01-15 to 2026-02-18)
- **Run by:** Michael Avila, with AI assistance (see [Provenance](#provenance))
- **Related:** [T16 verification report](T16_VERIFICATION_REPORT.md), [Public page reads](../../development/PUBLIC_READS.md), [Search](../../development/SEARCH.md), ADR-0051, ADR-0052, ADR-0053

## Purpose

Before the December 8 presentation, Kazim asked for confirmation that the merged code runs on the published Release 1 data from a fresh restore, with all four services and the live frontend. This record lists what was run, what passed and what was found. It isn't a full T16 evaluation. The [T16 report](T16_VERIFICATION_REPORT.md) maps it to the SRS checks.

## Setup

- **Restore:** a new PostgreSQL 18.6 container, with roles created from the four `infra/postgres/*-bootstrap.sql` scripts, following the restore steps in Kazim's export README.
- **Services:** records, analysis, coordinator and search, built from `e833415` and bound to loopback. The live frontend used the Vite dev server with `VITE_DATA_MODE=live` and the proxy in [API routing](../../../infra/api-routing/README.md).
- **Read-only:** the copy ran with the Records and analysis workers, the coordinator driver and automatic publishing all turned off. Nothing was fetched, analysed or published during the check.
- **Build:** JDK 27 with Maven 3.10.0. The export README names JDK 25.

## Restore matched the export

| Check | Result |
|---|---|
| Export checksums (`SHA256SUMS`) | All 8 files present matched. One listed file, `PACKAGE_CHECKS.json`, isn't in the package, so a check of every listed entry fails on it. |
| Flyway versions and checksums against `source-metadata.json` | Match: records 8, analysis 2, coordinator 5 |
| Row counts, all 43 tables | Match. No triggers were left disabled. |
| Coordinator current publication | `b12426cf`, coverage 2026-01-15 to 2026-02-18, 10 meetings |
| Search index built from the manifest | 630 rows. 211 record versions are searchable by title only (retained-only documents). |

## Automated tests on the same commit

| Check | Result |
|---|---|
| CI Verify, Java job ([run 47885222639](https://github.com/civic-tracker-team/local-civic-issue-tracker/actions/runs/47885222639)) | Passed: 515 tests run, 0 failures or errors, 6 skipped |
| Records service | 130 run, 0 skipped |
| Search service | 39 run, 0 skipped |
| Analysis service | 256 run, 6 skipped |
| Coordinator service | 90 run, 0 skipped |
| Vitest, run locally | 21 of 21 passed |
| Frontend production build, run locally | Passed |

CI covers the Java build only. The frontend and OCR checks aren't in CI.

## Demo walkthrough in live mode

All ten steps of the presentation demo script worked.

| Step | Observed |
|---|---|
| Home coverage card | 6 held and 4 skipped meetings, with skipped ones counted apart |
| Meetings list | 10 listings |
| January 21 meeting (1385) | Outcome reads as not established by the sources, while the minutes are in the collection. The "In short" section is below 87 record chips. |
| Issue with evidence | The passage expands and links to its record |
| Record and original PDF | The portal PDF opens (needs internet). The "Published" date is shown unformatted. |
| Search "short term rentals" | 4 issues, 12 records, 2 meetings |
| Search "reunion" | Finds the Reunión Especial listing |
| Outcome unavailable | `UNAVAILABLE`, with `minutesInCollection` true |
| Skipped meeting | Shown as not analysed, with no skip reason |
| Unpublished issue | The page says "Issue not found". The API answers 404 `NOT_PUBLISHED`. |

## Every published page answers, and nothing unpublished leaks

With the publication pinned, every page the manifest allows was requested:

- 26 issues, 10 meetings and 281 record versions (one per document): all returned 200.
- The 15 issues that exist in analysis but aren't in the publication: all returned 404 `NOT_PUBLISHED`, and none of them is in the search index.

## Findings

| Kind | Finding |
|---|---|
| Bug, small | A record's "Published" date shows raw, for example `2026-01-17T00:05:05.177`. `frontend/src/api/map.ts` passes `publicationDate` through without the `dayLabel` formatting that the retrieved date gets. |
| Data | Agenda items show portal item numbers such as "14343", because Records holds no item labels for this collection (`label` is null). |
| Layout | On large meetings, the outcome summary sits below the full record list. |
| Wording | The unpublished case is visible only in the API. Its problem detail reads "The analysis request could not be completed." |
| Cosmetic | A search hit that matches a record's title shows the meeting title as its snippet, with an empty highlight. |
| Cosmetic | "1 meetings" on a page, and an issue span reading "Jan 2026 to 2026". |
| Cosmetic | The Issues "Last activity" filter offers the years 2023 to 2025, which have no data in this collection. |
| Known limitation | The same ordinance appears as two issues, because Release 1 doesn't link issues across meetings (ADR-0049). |
| Open | Every authenticated internal request takes about 60 ms. See the [T16 report](T16_VERIFICATION_REPORT.md#open-finding-internal-request-floor). |

None of these was fixed before the presentation. They remain open unless a later commit says otherwise.

## Provenance

Claude Code (an AI coding assistant) carried out the restore, the page sweep, the timing scripts and this write-up in Michael's session. Michael reviewed the results and used the same stack for the December 8 demonstration. The scripts used local credentials and paths, so they're kept out of the repository.
