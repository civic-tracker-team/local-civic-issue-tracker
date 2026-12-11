# T16 verification report: Release 1 public side

- **Task:** T16 Integrated verification and evaluation (SPMP Revision 1, lead Michael Avila)
- **Date measured:** 2026-12-07
- **Commit:** `main` at `e833415`
- **Data:** publication `b12426cf-1757-31dc-9673-a00921a54d7c`, restored as in the [end-to-end check](RELEASE_1_END_TO_END_CHECK.md)
- **Status:** partial. This report covers the Release 1 slice agreed on November 18, 2026, and mainly the public side (T08 views, T09 search, T10 pages and frontend).

## Scope

The SPMP bases T16 on V-01 to V-30, PR-02 to PR-05 and NFR-01 to NFR-18. Release 1 was cut to a one-month slice on November 18, and T16 didn't get a separate evaluation window. What was done is:

- the automated test suites, run on the release commit
- one end-to-end run of the published collection from a fresh restore
- timings of the public routes and the search index
- a sweep of every published page and every unpublished issue

The SRS sets no speed targets, so the timings below are measurements, not pass or fail results. User-facing checks (PR-02 to PR-05), reference-query search quality and the manual inspections weren't run.

## Timings

One user over loopback on a desktop (AMD Ryzen 5 4600G). This isn't a load test.

| Measurement | Result | Runs |
|---|---|---|
| First page build of the publication (first request after start) | 6.2 to 8.8 s | 6 starts |
| Cached page read, pinned with `?publication=` | 2 to 4 ms | 5 per route |
| Cached page read, unpinned | 66 to 72 ms median, 76.8 ms highest p95 | 30 per route |
| Search query | 6.0 to 11.5 ms median, 20.1 ms max | 6 queries × 30 |
| Search index build | 40.2 to 40.4 s | 3 rebuilds |

Unpinned reads per route (30 runs each, after one warm-up):

| Route | Median | p95 |
|---|---|---|
| `GET /api/v1/collection` | 72.3 ms | 75.1 ms |
| `GET /api/v1/issues` | 71.8 ms | 76.8 ms |
| `GET /api/v1/issues/{id}` | 67.7 ms | 70.4 ms |
| `GET /api/v1/meetings` | 67.3 ms | 69.5 ms |
| `GET /api/v1/meetings/{id}` (101 records) | 68.2 ms | 70.4 ms |
| `GET /api/v1/records/{id}` | 66.4 ms | 70.0 ms |

Search queries (30 runs each):

| Query | Median | p95 |
|---|---|---|
| short term rentals | 11.5 ms | 14.7 ms |
| reunion | 7.3 ms | 8.6 ms |
| homeless navigation center | 11.0 ms | 13.9 ms |
| stop sign | 8.1 ms | 10.5 ms |
| budget | 9.8 ms | 12.0 ms |
| zzzz-no-match | 6.0 ms | 7.3 ms |

Records reads in the first build run 8 at a time since commit `9081cd8`. Before that, the first build took about 40 s.

### Open finding: internal request floor

Every authenticated internal request takes about 60 ms, even one rejected for a wrong password. Over the same connections, the public search route answers in about 7 ms.

- A direct read of the coordinator's current publication takes about 64 ms. This is the difference between unpinned reads, which ask the coordinator, and pinned reads.
- It isn't the bcrypt cost. With a cost-4 hash, the first build (8.6 s) and the index build (43.6 s) didn't get faster.
- Search reads Records one request at a time while indexing, so this floor may account for most of the 40 s index build.

The cause hasn't been found. With one publication it doesn't affect readers, because the index is built once and pinned reads skip the coordinator.

## Results against the SRS checks

Only checks with evidence from this work are listed as covered. "Partial" means the run exercised part of the check, not that the check passed.

| Check | Status | Evidence |
|---|---|---|
| V-02 Search test | Not measured | No reference queries with expected matches were agreed. |
| V-05 Overview inspection | Partial | The FR-38 outcome rule was checked on the January 21 meeting: `UNAVAILABLE`, with the minutes in the collection. Displayed topics and outcomes weren't compared with the official records. |
| V-07 Source-link test | Partial | One record's original link opened the portal PDF. Links weren't compared systematically with source references. |
| V-12 Keyboard demonstration | Not run | |
| V-19 Connection evidence and abstention | Partial | Vitest mapper cases check that inferred links are marked. On screen, the "may be incorrect" label appears on documented developments, but not on proposed or unclear ones or on issue search hits. Duplicate and wrong issue links, which ADR-0049 leaves to T16, weren't measured. One duplicate ordinance was seen. |
| V-22 Publication and failure visibility | Partial | All 15 unpublished issues return 404 `NOT_PUBLISHED` and are absent from search. All 317 published pages return 200. Failure blocking wasn't exercised. |
| V-23 Selectable search types | Partial | Issue, record and meeting results came back in one query, and retained-only record versions are searchable by title. Type selection combinations weren't checked one by one. |
| V-28 Development dataset restoration | Partial | Fresh restore with matching checksums, migration versions and row counts. Automatic resumption was prevented by configuration, not tested. |
| V-29 Coverage disclosure | Partial | The home page shows the coverage dates, record types and meeting counts. Coverage wording on empty search results wasn't checked. |

The other checks weren't evaluated as part of T16. Some are covered in part by component tests in the services, which are listed in the pull requests that added them.

## Automated tests

On `e833415`, [CI run 47885222639](https://github.com/civic-tracker-team/local-civic-issue-tracker/actions/runs/47885222639) ran 515 Java tests with no failures and 6 skipped. Vitest passed 21 of 21 locally. The [end-to-end check](RELEASE_1_END_TO_END_CHECK.md#automated-tests-on-the-same-commit) has the totals for each service.

## Not done

- Search quality against agreed queries (V-02)
- Keyboard-only use in Edge and Firefox (V-12)
- Measuring duplicate and wrong issue links (ADR-0049)
- Script-markup display test against imported content (V-11)
- User-facing checks PR-02 to PR-05
- A frontend CI job

## Provenance

Claude Code (an AI coding assistant) wrote the timing scripts, ran the measurements and drafted this report in Michael's session. Michael reviewed the numbers before they were used in the December 8 presentation.
