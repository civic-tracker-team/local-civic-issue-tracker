# System models and architecture

These figures describe the implemented Release 1 baseline at commit `e833415`, rather than every feature in the SRS. Each diagram has Mermaid source for GitHub, an editable SVG and a PNG export. The drawings describe the code and its contracts; they do not establish the factual accuracy of model findings.

PNG exports are 1,950 pixels wide with 300 dpi metadata, giving a print width of 6.5 inches. The ERDs and sequence diagrams also have numbered panel exports in [images](images/) so a report can place the panels on separate pages without reducing the type. Use the complete SVG for zooming, and the individual panels for a Word page.

## Context

Figure 1. Release 1 system context.

Residents and other readers browse published findings, inspect their sources and follow official links. A maintainer controls bounded runs and resolves halts, while PrimeGov supplies meeting listings and original records. Compared with SRS v2.0 Figure 1, this view separates that maintainer role from public readers and shows the video host separately from the record portal. The application boundary remains the same, but Release 1 uses explicit run commands and whole-run publication under [ADR-0051](../adr/ADR-0051-coordinator-run-control.md) and [ADR-0017](../adr/ADR-0017-run-publication.md). The figure leaves out internal services and storage, and it shows video as an external link rather than an analyzed input.

[Mermaid and comparison](context.md) | [SVG](context.svg) | [PNG](images/LocalCivicIssueTracker_context_v1.0_2026-12-09.png)

Source comparison: [SRS v2.0, section 2.2 and Figure 1](../srs/LocalCivicIssueTracker_SRS_v2.0.pdf), [coordinator guide](../../development/COORDINATOR_RUNS.md) and [public page guide](../../development/PUBLIC_READS.md).

## Components

Figure 2. One-machine services and owner APIs. Storage boxes state ownership in place of arrows. Each Java service uses only its own PostgreSQL schema.

The Java services own separate PostgreSQL schemas and obtain another service's data through its API, following [ADR-0008](../adr/ADR-0008-service-data-ownership.md). Records calls the Python OCR service for selected images, and analysis calls llama.cpp to tokenize inputs and generate findings. The frontend uses Vite's development or preview proxy, which routes search to search-service and other public pages to analysis-service under [ADR-0053](../adr/ADR-0053-public-page-routes-in-analysis.md). File storage keeps originals and analysis attempts separate from the database, while the OCR and model processes have no application SQL access. The figure leaves out credentials, ports and a production gateway, and it does not imply that OCR and model inference run together on the GPU.

[Mermaid](components.md) | [SVG](components.svg) | [PNG](images/LocalCivicIssueTracker_components_v1.0_2026-12-09.png)

Sources: [design overview](../design/DESIGN_OVERVIEW.md), [routing](../../../infra/api-routing/README.md), [Vite configuration](../../../frontend/vite.config.ts), the service READMEs and the API clients listed in [the call inventory](#component-call-inventory).

## Records ERD

Figure 3. Records schema through Flyway V8.

The model separates a document's identity, its byte versions, its observed portal references and its meeting or agenda contexts. A document's initial meeting is not its only possible context, which is why the final schema no longer has the two document-meeting constraints dropped in V5. Prepared content belongs to an exact version and artifact, and its units and segments retain the locations used by evidence under [ADR-0036](../adr/ADR-0036-prepared-content-revisions.md). Operation, acquisition and OCR tables preserve processing state without making the OCR service a data owner. The panels include every Records application table and foreign key, but leave out most audit fields, large payloads, checks, indexes, grants and the sealed-content trigger bodies.

[Mermaid](erd-records.md) | [SVG](erd-records.svg) | [Complete PNG](images/LocalCivicIssueTracker_erd_records_v1.0_2026-12-09.png)

Source: [Records migrations V1 to V8](../../../services/records-service/src/main/resources/db/migration/).

## Analysis ERD

Figure 4. Analysis schema through Flyway V2.

Each meeting analysis revision groups developments, evidence, issue mentions and associations, as [ADR-0048](../adr/ADR-0048-analysis-persistence-and-operation.md) specifies. Issue identity stays separate from the name used in one revision, while prior-context rows retain the earlier issue references supplied to that analysis. Join tables distinguish evidence supporting a development from evidence supporting its association with an issue. Records identifiers remain ordinary UUID values because their owner is another service, so this ERD does not draw cross-schema foreign keys. It includes every analysis table and foreign key but omits most audit fields, payloads, permission statements and non-key provenance hashes.

[Mermaid](erd-analysis.md) | [SVG](erd-analysis.svg) | [Complete PNG](images/LocalCivicIssueTracker_erd_analysis_v1.0_2026-12-09.png)

Source: [analysis migrations V1 and V2](../../../services/analysis-service/src/main/resources/db/migration/).

## Coordinator ERD

Figure 5. Coordinator schema through Flyway V5.

Run tables retain admission, ordered meetings, frozen source pins and maintainer actions, while publication tables retain the immutable collection readers can inspect. The `current_publication` row selects that collection in one local transaction under [ADR-0051](../adr/ADR-0051-coordinator-run-control.md). A publication source's primary key includes the meeting as well as the version, allowing the same original version to belong to more than one meeting. Source roles distinguish selected analysis input from retained-only originals, and only analysis input has a preparation ID under [ADR-0054](../adr/ADR-0054-select-analysis-documents-before-preparation.md). The ERD includes every coordinator table and foreign key but omits most audit, polling and attempt fields, JSON bodies, checks and indexes.

[Mermaid](erd-coordinator.md) | [SVG](erd-coordinator.svg) | [Complete PNG](images/LocalCivicIssueTracker_erd_coordinator_v1.0_2026-12-09.png)

Source: [coordinator migrations V1 to V5](../../../services/pipeline-coordinator-service/src/main/resources/db/migration/).

## Search ERD

Figure 6. Search schema through Flyway V4.

An index build names one publication, and `current_index` selects the complete build used by a search request. Entries represent issues, meetings and record parts, with record results grouped by pinned version under [ADR-0052](../adr/ADR-0052-search-index-per-publication.md). The final generated `document` column uses weighted, accent-insensitive full-text vectors, while the V4 aggregate supports exclusions across all parts of a record. Publication and target identifiers have no database foreign keys to other owners. The figure includes every search table and foreign key but leaves out timestamps, detail payloads, index definitions and the text-search functions and configuration.

[Mermaid](erd-search.md) | [SVG](erd-search.svg) | [PNG](images/LocalCivicIssueTracker_erd_search_v1.0_2026-12-09.png)

Source: [search migrations V1 to V4](../../../services/search-service/src/main/resources/db/migration/).

## Findings model

Figure 7. Findings, issue identity and supporting evidence.

The class model keeps evidence, developments and ongoing issues separate, following [ADR-0018](../adr/ADR-0018-evidence-development-issue-model.md). An issue mention records the name used in a revision, while an association links a development to the issue and records whether that relationship is source-stated or inferred. Date claims retain role, precision and uncertainty rather than treating a planned date as a completed action. Analysis constructs each quotation from exact prepared segments under [ADR-0039](../adr/ADR-0039-host-resolved-model-citations.md), and [ADR-0048](../adr/ADR-0048-analysis-persistence-and-operation.md) saves the resulting revision. The figure leaves out operation management, revision metadata and join-table identities, which the analysis ERD covers, and its storage cardinalities do not replace validation rules.

[Mermaid](findings-model.md) | [SVG](findings-model.svg) | [PNG](images/LocalCivicIssueTracker_findings_model_v1.0_2026-12-09.png)

Sources: [analysis entities](../../../services/analysis-service/src/main/java/org/civictracker/analysis/persistence/), [Candidates enums](../../../services/analysis-service/src/main/java/org/civictracker/analysis/domain/Candidates.java) and [FindingKind](../../../services/analysis-service/src/main/java/org/civictracker/analysis/domain/FindingKind.java).

## Run sequence

Figure 8. One bounded run, recovery and publication.

The coordinator freezes a range, obtains Records' discovery and preparation results, then sends whole meetings to analysis in chronological order. All preparation finishes before model work, allowing OCR and model inference to use separate GPU phases without changing ownership. A failed owner operation halts later work until a maintainer retries, skips the halted meeting or abandons the run, as [ADR-0051](../adr/ADR-0051-coordinator-run-control.md) requires. Successful continuation reaches READY, after which publication checks the revisions and advances one pointer in the coordinator transaction under [ADR-0017](../adr/ADR-0017-run-publication.md). The sequence leaves out repeated polling, authentication and owner-specific resume exchanges; uncertain execution still requires recovery at its owner, and abandon does not cancel it.

[Mermaid](run-sequence.md) | [SVG](run-sequence.svg) | [Complete PNG](images/LocalCivicIssueTracker_run_sequence_v1.0_2026-12-09.png)

Sources: [coordinator guide](../../development/COORDINATOR_RUNS.md), [run planner and persistence](../../../services/pipeline-coordinator-service/src/main/java/org/civictracker/coordinator/run/), [analysis operations](../../development/ANALYSIS_OPERATIONS.md) and [Records preparation](../../development/RECORDS_PREPARATION.md).

## Public read sequence

Owner: Michael Avila, drafted by Codex for review.

Figure 9. Public pages and search pinned to published collections.

Analysis assembles public pages from the manifest's exact revisions and source versions, rejecting an object outside that publication with `NOT_PUBLISHED` under [ADR-0053](../adr/ADR-0053-public-page-routes-in-analysis.md). Search builds its own complete index from owner APIs, then answers each query from one database snapshot under [ADR-0052](../adr/ADR-0052-search-index-per-publication.md). Search does not accept a publication parameter, so its returned index ID becomes the browser's pin for companion pages. This distinction matters while indexing lags publication, because a search can still name the earlier complete collection. The sequence leaves out cache eviction, transport checks and most error paths, and it locates Release 1 membership enforcement in the public readers rather than the internal owners.

[Mermaid](public-read-sequence.md) | [SVG](public-read-sequence.svg) | [Complete PNG](images/LocalCivicIssueTracker_public_read_sequence_v1.0_2026-12-09.png)

Sources: [public page guide](../../development/PUBLIC_READS.md), [search guide](../../development/SEARCH.md), [frontend live client](../../../frontend/src/api/live.ts), [public page assembly](../../../services/analysis-service/src/main/java/org/civictracker/analysis/published/) and [search queries](../../../services/search-service/src/main/java/org/civictracker/search/query/SearchQueries.java).

## Reading the ERDs

Table 1. Migration coverage of the ERDs.

The table counts application tables created by the migration files, not Flyway's own bookkeeping tables. All application tables appear; none is excluded from the four ERDs.

| Schema | Final migration | Application tables | Foreign-key constraints |
|---|---|---|---|
| records | V8 | 21 | 40 |
| analysis | V2 | 12 | 21 |
| coordinator | V5 | 10 | 11 |
| search | V4 | 3 | 2 |
| Total | | 46 | 74 |

Mermaid uses crow's-foot cardinalities and lists every primary-key and foreign-key column. A relationship label identifies the referencing columns and the referenced key, including composite constraints. Some columns participate in more than one constraint. Multiplicities follow nullability, primary or unique keys, and singleton slot or pointer rows.

In each SVG panel, the full table definition is on the left and referenced keys are on the right. An `F` label identifies a foreign key within that table, and matching labels beside columns identify its members. Repeated right-hand boxes refer to the same table, not extra tables. A referenced key can be a unique composite key rather than the primary key.

The four `flyway_schema_history` tables are left out because Flyway creates them outside the application migrations. The figures also omit most audit timestamps, large JSON and text payloads, non-key hashes, defaults, check expressions, non-key indexes, grants, functions and trigger bodies. The migration files remain authoritative for those details.

## Component call inventory

Table 2. Implementation evidence for the component arrows.

Each row names a real caller and the API it uses. Responses are implicit in the component view; no arrow authorizes direct access to another owner's tables.

| Caller | Owner and API | Implementation source |
|---|---|---|
| Frontend | Vite serves assets and proxies public GET requests | `frontend/src/api/live.ts`, `frontend/vite.config.ts` |
| Vite API proxy | Search `/api/v1/search`; analysis's other `/api/v1` routes | `frontend/vite.config.ts`, `PublicController`, `SearchController` |
| Coordinator | Records discovery, acquisition, preparation, status and result pages | `coordinator/owners/RecordsClient.java` |
| Coordinator | Analysis operations and exact revision reads | `coordinator/owners/AnalysisClient.java` |
| Analysis processing | Records receipts, versions and sealed content | `analysis/records/PreparedMeetingReader.java` |
| Analysis public pages | Coordinator current or pinned manifest; Records meetings and versions | `analysis/published/PublishedSources.java` |
| Search indexer | Coordinator current manifest; Records meetings, versions and pinned preparation; analysis revisions | `search/owners/PublishedSources.java` |
| Records | PrimeGov listing and original retrieval | `RecordDiscovery`, `RecordAcquisition`, `portal/primegov/PortalHttp.java` |
| Records | OCR `/internal/v1/ocr` | `records/ocr/OcrClient.java`, `civictracker_ocr/app.py` |
| Analysis | llama.cpp `/props`, `/apply-template`, `/tokenize`, `/completion` | `analysis/model/LlamaModelClient.java` |

Class paths in the table are relative to the named service's `src/main/java/org/civictracker/` package, except the frontend and Python paths. Each Java service's migrations and bootstrap script establish its schema access. [ADR-0008](../adr/ADR-0008-service-data-ownership.md) explains why the services use these APIs even when their schemas share a PostgreSQL database.

## Panel exports for reports

Table 3. Page-sized parts of the longer figures.

These panels preserve the complete figure's text size at a 6.5-inch print width. Panel numbers indicate reading order, not separate designs.

| Figure | PNG panels |
|---|---|
| ERD records | [1](images/LocalCivicIssueTracker_erd_records_panel_01_v1.0_2026-12-09.png), [2](images/LocalCivicIssueTracker_erd_records_panel_02_v1.0_2026-12-09.png), [3](images/LocalCivicIssueTracker_erd_records_panel_03_v1.0_2026-12-09.png), [4](images/LocalCivicIssueTracker_erd_records_panel_04_v1.0_2026-12-09.png), [5](images/LocalCivicIssueTracker_erd_records_panel_05_v1.0_2026-12-09.png), [6](images/LocalCivicIssueTracker_erd_records_panel_06_v1.0_2026-12-09.png), [7](images/LocalCivicIssueTracker_erd_records_panel_07_v1.0_2026-12-09.png), [8](images/LocalCivicIssueTracker_erd_records_panel_08_v1.0_2026-12-09.png) |
| ERD analysis | [1](images/LocalCivicIssueTracker_erd_analysis_panel_01_v1.0_2026-12-09.png), [2](images/LocalCivicIssueTracker_erd_analysis_panel_02_v1.0_2026-12-09.png), [3](images/LocalCivicIssueTracker_erd_analysis_panel_03_v1.0_2026-12-09.png), [4](images/LocalCivicIssueTracker_erd_analysis_panel_04_v1.0_2026-12-09.png), [5](images/LocalCivicIssueTracker_erd_analysis_panel_05_v1.0_2026-12-09.png) |
| ERD coordinator | [1](images/LocalCivicIssueTracker_erd_coordinator_panel_01_v1.0_2026-12-09.png), [2](images/LocalCivicIssueTracker_erd_coordinator_panel_02_v1.0_2026-12-09.png), [3](images/LocalCivicIssueTracker_erd_coordinator_panel_03_v1.0_2026-12-09.png) |
| ERD search | [1](images/LocalCivicIssueTracker_erd_search_panel_01_v1.0_2026-12-09.png) |
| run sequence | [1](images/LocalCivicIssueTracker_run_sequence_panel_01_v1.0_2026-12-09.png), [2](images/LocalCivicIssueTracker_run_sequence_panel_02_v1.0_2026-12-09.png), [3](images/LocalCivicIssueTracker_run_sequence_panel_03_v1.0_2026-12-09.png), [4](images/LocalCivicIssueTracker_run_sequence_panel_04_v1.0_2026-12-09.png) |
| public read sequence | [1](images/LocalCivicIssueTracker_public_read_sequence_panel_01_v1.0_2026-12-09.png), [2](images/LocalCivicIssueTracker_public_read_sequence_panel_02_v1.0_2026-12-09.png), [3](images/LocalCivicIssueTracker_public_read_sequence_panel_03_v1.0_2026-12-09.png) |
