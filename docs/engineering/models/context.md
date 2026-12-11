# Release 1 system context

Figure 1. Readers inspect published results; a maintainer controls bounded runs.

Compared with SRS v2.0 Figure 1, this view separates the maintainer from public readers and splits official sources into the PrimeGov portal and the linked video host. It retains one application boundary. Video playback stays outside that boundary, and Release 1 uses maintainer-triggered runs rather than scheduled imports.

```mermaid
flowchart LR
    readers["Residents and other readers<br/>Journalists, researchers, students and city staff"]
    system["Local Civic Issue Tracker<br/>Import and prepare records<br/>Analyze selected sources<br/>Browse and search published results"]
    maintainer["Maintainer"]
    portal["Official PrimeGov portal<br/>Meetings, agenda, minutes and attachments"]
    video["Official video links<br/>External video host"]
    readers -->|"Browse and search"| system
    system -->|"Results and source links"| readers
    maintainer -->|"Start, retry, skip, abandon or publish a run"| system
    system -->|"Progress and halt details"| maintainer
    system -->|"Retrieve selected listings and originals"| portal
    portal -->|"Official records and video URLs"| system
    readers -->|"Follow original links"| portal
    system -.->|"Expose video URL, without processing video"| readers
    readers -->|"Follow video link"| video
```

[PNG](images/LocalCivicIssueTracker_context_v1.0_2026-12-09.png) | [SVG](context.svg) | [Explanation and sources](README.md#context)
