# Deployment and components

Figure 2. One-machine service deployment with owner APIs and separate persistence.

Arrows point from the caller to the API owner or its storage. The Vite proxy is the implemented development and preview routing arrangement, not a selected production gateway. OCR and model inference run in separate phases on the same GPU; the figure does not imply simultaneous inference. The browser can run on another machine.

```mermaid
flowchart TB
    browser["Frontend in a reader's browser<br/>React and TypeScript, live data mode"]
    portal["Public PrimeGov portal"]
    subgraph host["One application machine, configurable process endpoints"]
      routing["Vite server or preview<br/>Frontend assets and API proxy"]
      analysis["Analysis, Java<br/>Worker, findings and public page routes"]
      search["Search, Java<br/>Indexer and public search route"]
      coordinator["Coordinator, Java<br/>Run driver and publication routes"]
      records["Records, Java<br/>Discovery, acquisition and preparation"]
      ocr["OCR, Python and FastAPI<br/>Selected-image inference"]
      model["Model runtime, llama.cpp<br/>Tokenization and completion"]
      subgraph database["One PostgreSQL database"]
        rdb[("records schema")]
        adb[("analysis schema")]
        cdb[("coordinator schema")]
        sdb[("search schema")]
      end
      rfiles["Records file storage<br/>Originals, captures and preparation scratch"]
      afiles["Analysis file storage<br/>Inputs, replies and attempt receipts"]
      weights["Model weights and OCR model files"]
    end
    browser -->|"Assets and public GET requests"| routing
    routing -->|"/api/v1/search"| search
    routing -->|"Other /api/v1 pages"| analysis
    coordinator -->|"Discovery, acquisition, preparation and receipts"| records
    coordinator -->|"Analyze operations and revision reads"| analysis
    analysis -->|"Receipts, versions and sealed prepared text"| records
    analysis -->|"Current or pinned manifest"| coordinator
    search -->|"Current manifest"| coordinator
    search -->|"Pinned meetings, versions and prepared text"| records
    search -->|"Pinned analysis revisions"| analysis
    records -->|"Selected image, /internal/v1/ocr"| ocr
    analysis -->|"/props, /apply-template, /tokenize and /completion"| model
    records -->|"Fetch listings and originals"| portal
    records -->|"Own schema only"| rdb
    analysis -->|"Own schema only"| adb
    coordinator -->|"Own schema only"| cdb
    search -->|"Own schema only"| sdb
    records --> rfiles
    analysis --> afiles
    ocr --> weights
    model --> weights
```

[PNG](images/LocalCivicIssueTracker_components_v1.0_2026-12-09.png) | [SVG](components.svg) | [Explanation and sources](README.md#components)
