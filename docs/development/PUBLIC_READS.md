# Public page reads

Analysis-service serves the browser's issue, meeting and record pages under `/api/v1`. Every page comes from one published collection, and only what that publication's manifest names is reachable. [ADR-0053](../engineering/adr/ADR-0053-public-page-routes-in-analysis.md) records the design. Search is a separate public route on search-service ([Search](SEARCH.md)).

## Configure owners

The routes read the coordinator's publications and Records' metadata. Analysis reads its own saved revisions directly.

| Environment setting | Purpose |
|---|---|
| `ANALYSIS_COORDINATOR_BASE_URL`, `_USER`, `_PASSWORD` | A coordinator publication-reader identity |
| `ANALYSIS_COORDINATOR_TIMEOUT_SECONDS` | Timeout for each coordinator request |
| `ANALYSIS_RECORDS_BASE_URL`, `_USER`, `_PASSWORD`, `_TIMEOUT_SECONDS` | A Records read-only caller, shared with analysis processing |

Base URLs use HTTPS, or plain HTTP to `127.0.0.1` or `[::1]`, with no path. Owner redirects are not followed. The service starts without these settings. Until they are set, public routes return 503 `PUBLIC_READS_UNCONFIGURED`.

## Routes

All routes are GET, need no identity and return JSON with `Cache-Control: no-store`. They create no session or cookie. Each takes an optional `publication` ID. Without it, the coordinator's current publication is read. Every response includes `publicationId`, and the frontend sends it with later reads so related pages come from the same collection. The frontend's first reads go out together without a pin. If one of them is answered by a different publication than the first answer, the frontend reads it again under the first answer's pin.

| GET route | Response |
|---|---|
| `/api/v1/collection` | Coverage date ranges, record types, meeting count by disposition, record and issue counts (FR-43, FR-44) |
| `/api/v1/issues` | Issues with a published development, most recently active first |
| `/api/v1/issues/{id}` | The issue's summary sentences, timeline and supporting records |
| `/api/v1/meetings` | Published meetings, newest first |
| `/api/v1/meetings/{id}` | Agenda items with their records, the meeting's records and developments, outcomes, video link and neighbours |
| `/api/v1/records/{id}?version=` | One published version of a record, its other published versions and the developments citing it |

`records/{id}` without `version` shows the version pinned by the latest meeting that includes the record. A record with no linked development is still returned (FR-37).

Every record reference and record version has `analyzed`. It is false for a manifest source with role `RETAINED_ONLY`: an original kept for the meeting that analysis didn't read. Such a record has no developments, and the browser says so rather than implying nothing relevant is in it.

### Developments and passages

A development has its saved `description`, `kind`, `status`, all saved `dates` and the `displayDate` used for the timeline. A known occurrence date is shown. Otherwise the display date is the meeting date with role `MEETING`, which the browser shows as "reported or discussed" (FR-29, FR-30). Dates keep their saved precision and `approximate` flag (FR-31). `PLANNED` dates stay separate, and the browser presents them as expected (FR-32).

Each passage has the exact saved text, its record version and meeting, and a location:
- `pdf`: a page and its printed label
- `html`: the portal agenda item and its label

`label` reads like "Minutes, page 3" or "Agenda, 9. Navigation Center funding". `record.originalUrl` is the portal link for that version, or null (FR-07). Issue links carry `basis` `SOURCE_STATED` or `INFERRED`, and inferred links must be shown as possibly wrong (FR-22, FR-45). An issue's `inferredOnly` marks an issue whose every link was inferred.

### Meeting outcomes

`outcomes.status` is:
- `RECORDED` when the meeting has ACTION developments, which are listed in `developmentIds`
- `UNAVAILABLE` when the published sources establish none
- `CANCELLED` for a cancelled meeting

An EARLIER_ACTION reports an action taken before the meeting, so it isn't counted as one of this meeting's outcomes. `minutesInCollection` says whether a published record for the meeting has a type containing "Minutes", so the page doesn't read missing minutes as "no action was taken" (FR-38). Outcomes are not attributed to individual agenda items.

Meeting `disposition` is `ANALYZED`, `CANCELLED`, `SKIPPED` or `NO_RETAINED_ORIGINALS`, as in the manifest. Only analyzed meetings have developments. The manifest's `skipReason` is a maintainer note, often with internal codes, so it is not served. A skipped listing may duplicate a held meeting, so the browser counts skipped meetings apart from scheduled and held ones.

## Membership and caching

A publication's pages are built from its manifest alone:
- each meeting from Records `/internal/v1/meetings/{id}`
- each `ANALYZED` meeting's exact revision from analysis's own store
- each pinned document and version from Records

Unpinned versions, issue histories and document current pointers are never read.

Each manifest source has a `role`. An `ANALYSIS_INPUT` source names the one `preparationId` analysis read, and a `RETAINED_ONLY` source has none. These fail the whole publication with 503 `PUBLICATION_MISMATCH`:
- a source whose role and preparation disagree, or a version pinned to two preparations
- a revision that doesn't match its manifest meeting
- a revision that cites a version outside the manifest, a retained-only version, or a preparation other than the pinned one
- saved data that fails the T08 read-side checks

All pages of a publication are built on its first request and kept in memory under its ID. Records reads run up to eight at a time, and the first failure in manifest order is the one reported. Up to three publications are kept. A failed build is not kept, and the next request tries again. Agenda items, version titles, record types and portal links come from Records at build time rather than from the manifest.

Official and video links are offered only as absolute `http` or `https` URLs without user information. Source text is plain text with control characters removed. Render it as text, never as markup (NFR-02).

## Errors

Problems follow RFC 9457 with a stable `code` and a `correlationId`. Owner details appear only in the service log.

| Status and code | Meaning |
|---|---|
| 503 `NO_PUBLICATION` | Nothing has been published yet |
| 404 `PUBLICATION_NOT_FOUND` | The `publication` ID is unknown to the coordinator |
| 404 `NOT_PUBLISHED` | The issue, meeting, record or version is not in this publication |
| 503 `PUBLIC_READ_UNAVAILABLE` | An owner was unreachable or failed; retry later |
| 503 `PUBLICATION_MISMATCH` | Owner data contradicts the manifest |
| 503 `PUBLIC_READS_UNCONFIGURED` | Owner settings are missing |
| 400 `INVALID_REQUEST` | A malformed ID |
| 404 `NOT_FOUND` | Any other path or method under `/api/v1` |

## Verify

`tools/verify-java.ps1` runs `PublishedCollectionTests`, which uses loopback owners without Spring, and `PublicReadsHttpTests`, which drives the routes over HTTP. They use a synthetic three-meeting publication and cover:
- an unpublished revision, an unpinned version and a later meeting under an earlier pin, none of which appear
- FR-38 outcomes, including an earlier action and missing minutes
- unlinked records, retained-only originals, cancelled meetings, and a skipped meeting whose reason is not served
- concurrent reads that report the first failure in manifest order
- a citation that crosses a page break, shown as one passage per page
- source roles that disagree with their preparation, and citations of a retained-only version or another preparation
- rejected script URLs
- a citation outside the manifest and a revision of another meeting
- route and method restrictions
- serving a built publication from memory, and not keeping a failed build

Frontend mappers are tested with `npm test` in `frontend/`.
