# Local Civic Issue Tracker

Find out what the San Bernardino City Council did on a matter, with the official passage behind each statement.

City council records are public, but following one matter across meetings is slow. A reader has to find the right meetings, open their agendas and minutes, and search long packets. One regular meeting's agenda packet in our collection is 1,470 pages. This project collects the council's records, uses a local language model to find what was proposed, discussed and decided, and shows each finding next to the exact passage it came from.

Kazim Yigit Ablay and Michael Avila built it for CSE 6550 in fall 2026.

## How it works

1. **Collect.** The records service downloads meeting listings and documents from the city's PrimeGov portal and keeps every original file unchanged.
2. **Read.** It extracts text with page locations and runs OCR on scanned pages.
3. **Analyze.** The analysis service sends one meeting at a time to a language model on a local GPU. The model points to line numbers, and the Java code copies the quote from the stored text, so every quote matches the record word for word.
4. **Publish.** The coordinator processes a date range one meeting at a time. It publishes the range only when every meeting is analyzed or explicitly skipped.
5. **Browse.** The website shows issues, meetings and records from the published collection, with keyword search.

## Release 1

Release 1 covers council meetings from January 15 to February 18, 2026. It has 10 meeting listings, of which 6 were analyzed and 4 were skipped. The system kept 281 documents, analyzed 70 of them and produced 26 issues.

The published pages and search work on this real collection, and every finding links to its source passage. Issues do not yet continue across meetings, because the model did not connect new findings to issues from earlier meetings, so each of the 26 issues covers one meeting. We did not measure search quality or the accuracy of the model's statements against an agreed reference. Scheduled updates, re-analysis and correction histories are future work.

The Java CI run for the release passed 509 of 515 tests. The other 6 need private data and were skipped.

## Built with

- Java 25 and Spring Boot 4.1.2 for the four backend services: records, analysis, coordinator and search
- PostgreSQL 18.6, with one schema per service and full-text search
- Python 3.12 and PaddleOCR PP-OCRv6 for OCR
- llama.cpp running Qwen3.5-9B (Q4_K_M) for analysis
- React, TypeScript and Vite for the website

## Running it

The [development guide](docs/development/README.md) covers building, testing and starting the services. The repository does not include the city records or the published data. The team keeps a database export of Release 1, and the [release notes](docs/engineering/releases/RELEASE_NOTES_v1.0.0.md#restore-a-read-only-copy) explain how to restore it for read-only browsing.

## Team

| Member | GitHub | Built |
| --- | --- | --- |
| Kazim Yigit Ablay | [kya20](https://github.com/kya20) | Records, OCR, model integration, analysis storage, the coordinator and the Release 1 run |
| Michael Avila | [neitherWorks](https://github.com/neitherWorks) | Finding views, search, public pages, the website and public-side testing |

## Engineering dossier

The final release is [v1.0.0](https://github.com/civic-tracker-team/local-civic-issue-tracker/releases/tag/v1.0.0), and its application code is commit `e833415`. The [full dossier index](docs/engineering/README.md) lists every artifact with its version, owner, status and date. This table points to the main document in each area.

| Area | Main documents | Status |
| --- | --- | --- |
| Final report | [Final report v1.0](docs/engineering/releases/LocalCivicIssueTracker_FinalReport_v1.0.pdf) and [presentation deck](docs/engineering/releases/LocalCivicIssueTracker_FinalPresentation.pdf) | Baselined |
| Product and requirements | [SRS v2.1](docs/engineering/srs/LocalCivicIssueTracker_SRS_v2.1_2026-12-09.pdf), with earlier versions in [srs/](docs/engineering/srs/) | Baselined |
| Models and architecture | [Models](docs/engineering/models/README.md), [architecture decisions](docs/engineering/adr/README.md) and [design](docs/engineering/design/README.md) | Revised |
| Planning and risk | [SPMP Revision 2](docs/engineering/spmp/LocalCivicIssueTracker_SPMP_Rev2_2026-12-09.pdf), [change request CR-01](docs/engineering/planning/CR-01_Release1_Replan.md) and [iterations and backlog](docs/engineering/planning/ITERATIONS_AND_BACKLOG.md) | Baselined |
| Quality, security and testing | [Verification summary](docs/engineering/verification/VERIFICATION_SUMMARY.md), [end-to-end check](docs/engineering/verification/RELEASE_1_END_TO_END_CHECK.md) and [CI workflow](.github/workflows/verify.yml) | Revised |
| AI engineering and provenance | [AI engineering log](docs/engineering/ai-provenance/AI_ENGINEERING_LOG.md) | Revised |
| Release and reflection | [Release notes and restore guide](docs/engineering/releases/RELEASE_NOTES_v1.0.0.md) | Baselined |
| Traceability | [Traceability matrix](docs/engineering/TRACEABILITY.md) | Revised |