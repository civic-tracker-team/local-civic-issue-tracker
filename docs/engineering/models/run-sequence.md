# One bounded run

Figure 8. Durable owner commands, explicit recovery and one publication transaction.

The sequence compresses asynchronous submission and polling into owner calls. Acquisition and preparation finish across the run before model work begins. A skipped or abandoned path is an alternative to successful continuation, not an automatic recovery policy. The publication transaction is local to the coordinator schema; revision checks happen before it. A pointer conflict rolls back new manifest rows and leaves the earlier publication current.

```mermaid
sequenceDiagram
    actor M as Maintainer
    participant C as Coordinator
    participant R as Records
    participant O as OCR
    participant A as Analysis
    participant L as llama.cpp
    participant D as Coordinator schema
    M->>C: POST /internal/v1/runs, range, selection and declared skips
    C->>D: Admit slot, freeze range and settings
    C->>R: Submit discovery, poll operation and read meetings
    R-->>C: Dated listings and cancellation evidence
    C->>C: Freeze ordered meeting list, account for declared skips
    loop Every non-skipped meeting, before any analysis
      C->>R: Submit acquisition, poll and read originals
      C->>R: Submit preparation with documentSelection
      R->>R: Native extraction and profile routing
      opt Selected images need OCR
        R->>O: POST /internal/v1/ocr, execution reference and image
        O-->>R: Literal text, locations and provenance
      end
      R-->>C: Sealed preparation IDs and retained originals
      C->>D: Save ordered pins, roles and preparation IDs
    end
    Note over C,L: Finish preparation, switch GPU phase before model work
    loop Selected meetings in chronological order
      C->>C: Freeze exact request with strictly earlier revisions
      C->>A: Submit analyze operation, poll its saved state
      A->>R: Check receipts and read pinned sealed text
      A->>L: Verify runtime, count tokens and request completion
      L-->>A: Structured findings and line ranges
      A->>A: Resolve exact quotes, validate and save revision
      alt Operation succeeds
        A-->>C: SUCCEEDED and exact revision ID
        C->>D: Save revision, continue with next meeting
      else Operation fails
        A-->>C: FAILED with error code
        C->>D: HALTED, block later meetings
        C-->>M: Halt ID, code and retry hint
        alt Maintainer retries
          M->>C: POST retry with current haltId
          C->>C: Increment attempt, resubmit on reconciliation
        else Maintainer skips halted meeting
          M->>C: POST skip with haltId and reason
          C->>D: SKIPPED, no revision or prior context
        else Maintainer abandons
          M->>C: POST abandon with reason
          C->>D: ABANDONED, free slot, do not publish
        end
      end
    end
    Note over C,A: Uncertain owner execution waits for owner recovery, not automatic takeover
    opt Run continues and every meeting is accounted for
      C->>D: READY, hold slot
      M->>C: POST publish, or driver calls same step when enabled
      C->>A: Recheck exact revision headers and evidence versions
      rect rgb(239,245,247)
        C->>D: Begin transaction, insert cumulative manifest
        C->>D: Compare-and-set current_publication against frozen base
        C->>D: Mark PUBLISHED and release slot, commit
      end
      C-->>M: Publication ID, repeating publish returns the same ID
    end
```

[PNG](images/LocalCivicIssueTracker_run_sequence_v1.0_2026-12-09.png) | [SVG](run-sequence.svg) | [Explanation and sources](README.md#run-sequence)
