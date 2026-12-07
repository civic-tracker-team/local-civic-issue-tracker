# ADR-0053: Serve public pages from analysis, pinned to one publication

- **Status:** Accepted
- **Date:** 2026-11-27
- **Decider:** Michael Avila
- **Related requirements:** FR-04, FR-05, FR-07, FR-08, FR-22, FR-23, FR-29 to FR-32, FR-37, FR-38, FR-43 to FR-45; NFR-02, NFR-03, NFR-13; V-05, V-07, V-08, V-11, V-29
- **Related decisions:** ADR-0002, ADR-0017, ADR-0031, ADR-0044, ADR-0048, ADR-0050, ADR-0051, ADR-0052

## Context

T10 provides the frontend and the API routing for search, inspection, timelines and evidence navigation. Search already has a public route (ADR-0052). Issue, meeting and record pages have none, so the screens still read sample data (ADR-0044).

Under ADR-0050, the T10 routes assemble each page. They choose the pinned manifest's revisions, read agenda items and record lists from Records, add the T08 views and decide FR-38. Under ADR-0051's Release 1 exception, those routes are also the membership boundary. Records and analysis don't check publication IDs, and analysis holds revisions that were never published.

T08's `FindingViews` is a Java class inside analysis-service. Analysis already has a Records client, and it reads its own saved revisions without HTTP. The SPMP leaves the gateway product open, and `infra/api-routing` does not add a gateway service.

## Decision

- **Host.** Analysis-service serves the public page routes under `/api/v1`: `collection`, `issues`, `issues/{id}`, `meetings`, `meetings/{id}` and `records/{id}`. They need no identity and accept GET only. Any other `/api/v1` path or method returns 404. Remote callers need HTTPS, as the internal routes do.
- **Pinning.** Each route takes an optional `publication` ID. Without one, it reads the coordinator's current publication. Each response names the publication it came from, and the browser sends that ID with its later page reads.
- **Membership.** A publication's pages are built only from what its manifest names:
  - its meetings, read from Records
  - its exact analysis revisions, read from analysis's own store
  - its pinned document versions

  An issue, meeting, record or version outside the manifest returns 404. A revision that cites a version outside the manifest, or doesn't match its manifest meeting, fails the whole publication rather than one page. So does a citation of a `RETAINED_ONLY` source or of any preparation other than the one the manifest pins for an `ANALYSIS_INPUT` source. Retained-only records stay readable and are marked as not analyzed.
- **Assembly.** All pages of a publication are built at once and kept in memory under its ID, since published manifests are immutable. Records reads run up to eight at a time. Up to three publications are kept. A build that fails is not kept, so the next request tries again.
- **FR-38 at meeting level.** A meeting's recorded outcomes are its ACTION developments. An EARLIER_ACTION reports an action taken before the meeting, so it doesn't count as an outcome of this meeting. With no ACTION, the page says outcomes are unavailable in these sources. It also says whether a minutes record is in the collection, so a gap never reads as "no action was taken". A record counts as minutes when its type, which is its portal template name, contains "Minutes". Outcomes are not attributed to individual agenda items, because PDF minutes don't locate an action within one.
- **Skipped meetings.** A skipped meeting is shown as not analyzed. The manifest's skip reason is a maintainer note and is not served. Coverage counts skipped listings apart from scheduled and held meetings, because a skipped listing may duplicate a held meeting.
- **Safe links and text.** Official and video links are passed only when they are absolute `http` or `https` URLs without user information. Control characters are removed from source text, and the browser renders all of it as plain text (NFR-02).
- **Routing.** In development, the Vite proxy sends `/api/v1/search` to search-service and other `/api/v1` paths to analysis-service. The route table is in `infra/api-routing/README.md`. No gateway product is chosen.
- **Browser.** `VITE_DATA_MODE=live` switches the screens' API functions from sample data to these routes. Mappers turn the wire responses into the existing browser types.

## Alternatives considered

- **A separate public-read service.** It would isolate interactive reads from analysis processing. However, `FindingViews` would have to move into a shared library, or analysis would need new view endpoints, which costs more before the December 1 candidate.
- **Page routes in search-service.** Search already pins manifests, but ADR-0052 rejected putting page assembly there.
- **Calling each owner per request.** This avoids caching but repeats every Records read and membership check on each page.
- **Per-item outcomes.** These could be attributed only from HTML agenda evidence. Most items would then read "unavailable" even when the minutes record the vote.

## Consequences

- **Positive:**
  - Membership is enforced in one place, and every page of a publication passes the T08 read-side checks or none does.
  - A new publication is read from its owners once.
  - The screens keep their types and gain live data without being rewritten.
- **Negative:**
  - Public reads share a process with the analysis worker. That worker mostly waits on the model runtime, but heavy reads still compete for its threads and database pool.
  - Some values come from Records at build time rather than from the manifest: agenda items, the version title, the record type and the portal link. A later unpublished run can change them, as ADR-0052 notes for search.
  - The minutes test relies on PrimeGov template names.
  - The first request for a new publication waits while it is built.
- **Follow-ups:**
  - Check the FR-38 rule against V-05 meetings.
  - Run the T14 integration against published data.
  - Settle a production routing product and its trusted HTTPS configuration.
  - Consider owner-side membership checks (ADR-0051).

## AI assistance and provenance

On November 27, 2026, Claude proposed the host, the FR-38 rule, the base branch and the frontend test tooling. Michael chose analysis-service, the meeting-level rule, a base that merges PRs #6 and #9, and Vitest. While implementing, Claude narrowed the rule so that EARLIER_ACTION doesn't count as an outcome. Claude implemented the routes, the client and the tests, and drafted this record. On December 1, 2026, after the coordinator manifest gained source roles and pinned preparations (PRs #8 and #10), Claude added the role and preparation checks, the `analyzed` flag and the skip reason at Michael's direction. On December 3, 2026, after a read-only check against the Release 1 publication found that all four skipped meetings were duplicate portal listings whose reasons cite internal codes, Michael chose to count skipped meetings apart from held ones and to keep skip reasons off public pages. At his direction Claude made those changes and made the Records reads concurrent. On December 4, 2026, Kazim reviewed PR #12. He agreed that EARLIER_ACTION is not an outcome of the meeting, and he asked for fixes to two live-page bugs, which Claude made. On December 5, 2026, Michael confirmed the EARLIER_ACTION rule and accepted this record. No integration with live coordinator, Records or search services is claimed.
