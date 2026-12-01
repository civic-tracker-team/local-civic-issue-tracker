# Search

The search service finds issues, records and meetings in the current published collection. It keeps a PostgreSQL full-text index for each publication and serves one public route. Matching is keyword search with selectable result types. Detailed ranking remains open for later releases ([ADR-0052](../engineering/adr/ADR-0052-search-index-per-publication.md)).

## Configure database and owners

Provision a `search` schema with separate migration and runtime roles. `infra/postgres/search-bootstrap.sql` takes the psql variables `migration_role`, `migration_password`, `runtime_role` and `runtime_password`. Flyway grants the runtime role access to the index tables and nothing else. The bootstrap also installs PostgreSQL's `unaccent` extension in the `search` schema, so run it as a database superuser on a server that has the contrib modules. The official `postgres` images include them.

| Environment setting | Purpose |
|---|---|
| `SEARCH_DB_URL`, `SEARCH_DB_USER`, `SEARCH_DB_PASSWORD` | Runtime database connection |
| `SEARCH_MIGRATION_USER`, `SEARCH_MIGRATION_PASSWORD` | Flyway migration role |
| `SEARCH_INDEXER_ENABLED` | `true` to poll the coordinator and build indexes; default `false` |
| `SEARCH_INDEXER_DELAY` | Delay between polls, default `PT30S` |
| `SEARCH_INDEXER_INITIAL_DELAY` | Delay before the first poll, default `PT0S` |
| `SEARCH_OWNER_TIMEOUT` | Timeout for each owner request, default `PT30S` |
| `SEARCH_COORDINATOR_BASE_URL`, `_USER`, `_PASSWORD` | A coordinator publication-reader identity |
| `SEARCH_RECORDS_BASE_URL`, `_USER`, `_PASSWORD` | A records read-only caller |
| `SEARCH_ANALYSIS_BASE_URL`, `_USER`, `_PASSWORD` | An analysis read-only caller |

Owner base URLs must use HTTPS, or plain HTTP to `127.0.0.1` or `[::1]`. They have no path, query or user information. Search does not follow redirects. Owner passwords are the plaintext halves of the bcrypt identities configured on each owner. With the indexer disabled, search starts without owner settings and serves whatever index it already has.

Enable the indexer in one search process only. Two indexers could save an older publication after a newer one and move the current index back until the next poll. Search reads prepared content 20 units per page, so Records' `records.preparation.max-read-units` must stay at 20 or more, which is its default.

## Indexing

Each poll reads `GET /internal/v1/publications/current` from the coordinator. A 404 with code `NO_PUBLICATION` means nothing is published yet; any other 404 is a failure, such as a wrong base URL. If the publication already has the current index, nothing happens. Otherwise search reads only what that manifest names:
- each meeting from Records `/internal/v1/meetings/{id}`
- each ANALYZED meeting's exact revision from analysis `/internal/v1/meeting-analyses/{revisionId}`
- each pinned document and version, and that version's prepared content

Records and analysis do not check publication membership in Release 1 (ADR-0051), so this restriction is the only membership boundary. Search never reads `/issues/{id}`, document current pointers or unpinned versions. A revision that does not match its manifest meeting fails the build, and so does one that cites a version outside the manifest.

Each manifest source entry has a `role`. A record's indexed text comes only from the preparation the manifest pins:
- **`ANALYSIS_INPUT`** sources name a `preparationId`. Search indexes exactly that preparation. It must be sealed and must match anything the revisions cite, or the build fails.
- **`RETAINED_ONLY`** sources have a null `preparationId`. Search indexes them by title, agenda item and meeting only, even when Records holds a sealed preparation of that version, for example from an abandoned run. Revisions may not cite them.

A source whose role and preparation disagree, or a manifest that pins two preparations for one version, is rejected. A pinned preparation with no text is also indexed by title only. Responses report how many records were indexed by title only.

Content is read page by page until Records reports no next page. The unit count must stay the same on every page.

**The record title is read from Records at build time, not from the manifest.** It comes from the version's latest observation, which may belong to an unpublished run. For listed records it also sets the record type.

The whole index and the current-pointer move commit in one transaction, and older indexes are then deleted. If an owner read fails or returns inconsistent data, nothing is written. Searches keep using the previous collection, and the next poll tries again. Failures are logged with a stable code such as `OWNER_UNAVAILABLE` or `PUBLICATION_MISMATCH`.

## What is searchable

| Type | Label | Also matched |
|---|---|---|
| Issues | The issue's name at its latest mention among the published revisions | Earlier names, and descriptions of developments linked to the issue |
| Records | The portal title of the pinned version | Agenda item, meeting title and each prepared page or agenda section. Each pinned version is one hit, so two pinned versions of a document give two hits with the same `id`. |
| Meetings | The meeting title | Agenda item labels and the meeting's development descriptions |

Every published meeting is searchable, including cancelled, skipped and empty ones. A record without any issue link stays searchable (FR-37). Text uses an `english` configuration that ignores accents, so word forms such as "approve" and "approved" match, and "reunion" matches "Reunión". Labels rank above context, and context ranks above body text.

## Search route

`GET /api/v1/search` is public and needs no identity. It accepts:

| Parameter | Meaning |
|---|---|
| `q` | Required, 1 to 200 characters. Words must all match. Quoted phrases, `or` and `-word` follow PostgreSQL `websearch_to_tsquery`. In a record, the words must match its title, agenda item and meeting, together with one page or agenda section. `-word` excludes a record that contains the word anywhere. |
| `types` | `issues`, `records`, `meetings`, comma-separated or repeated. All three when omitted. |
| `limit` | Results per selected type, 1 to 50, default 10 |
| `offset` | Results to skip in each selected type, 0 to 1000, default 0 |

A response reads one index in a single snapshot:

```json
{
  "collection": {
    "publicationId": "…",
    "indexedAt": "2026-11-25T08:00:00Z",
    "coverage": [{ "from": "2026-10-01", "to": "2026-10-31" }],
    "recordTypes": ["Agenda", "Attachment", "Minutes"],
    "meetingCount": 3,
    "recordsSearchedByTitleOnly": 0
  },
  "query": { "q": "parking", "types": ["issues", "records"], "limit": 10, "offset": 0 },
  "totals": { "issues": 1, "records": 3 },
  "issues": [ … ],
  "records": [ … ]
}
```

Lists and totals appear only for the selected types (FR-36). `collection` lets the frontend state that results cover only the selected imported records and show the collection's date range and record types (FR-43, FR-44). Empty results include it as well. Coverage ranges carry dates, not committees, so they do not prove a committee had no meetings.

Each hit has `id`, `label`, `date`, `location`, `snippet` and `details`. `versionId` is set only for records. A hit's `snippet` is a list of `{text, match}` fragments of plain source text, and `match` marks matched words. Fragments are never markup, so render them as text. PostgreSQL's headline function can drop tag-like text such as `<b>` from a snippet. Snippets are previews: the record page shows the exact text.

| Type | `date` | `details` |
|---|---|---|
| Issues | Latest meeting mentioning it | `firstDate`, `latestDate`, `meetingCount`, `developmentCount`, `inferredOnly` |
| Records | Earliest meeting that includes it | `documentId`, `meetingId`, `meetingIds`, `meetingDate`, `meetingTitle`, `recordType`, `itemLabel`, `textSearched`, `issues` |
| Meetings | Meeting date | `officialId`, `committeeId`, `disposition`, `recordCount` |

`textSearched` is false when the record was indexed by title only. A record's `issues` lists `{id, inferred}` for issues whose association evidence cites that version. `inferredOnly` marks an issue whose every published development link was inferred. The frontend should show the FR-45 caution for both. `location` is a record's best-matching page, such as "Page 2", or its agenda item.

Before the first index exists, the route returns 503 with `NO_PUBLISHED_INDEX`. Invalid requests return 400 with `INVALID_QUERY`, `INVALID_TYPE`, `INVALID_PAGE` or `INVALID_REQUEST`; a query containing control characters is `INVALID_QUERY`. Every other route and method returns 404, and so does a request that accepts only non-JSON types such as `text/html`. Responses use `Cache-Control: no-store` and RFC 9457 problems with `code` and `correlationId`. Search creates no sessions or cookies. Remote callers need HTTPS as reported by the servlet connection, so API routing needs a trusted deployment configuration.

## Verify

`tools/verify-java.ps1` provisions the search schema in its isolated database and runs the search tests. They build a real index from loopback stand-ins for the coordinator, records and analysis, using a synthetic publication. The tests cover:
- reference queries and every type combination (V-02, V-23)
- unlinked records, inferred links and cancelled meetings
- empty-result coverage (V-29)
- data outside the manifest, which must never be indexed
- failed rebuilds that keep the previous collection
- request validation and the runtime role's permissions
