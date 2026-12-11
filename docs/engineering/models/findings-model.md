# Findings domain model

Figure 7. Issues, meeting-local mentions, developments and their separate evidence links.

The class names describe the persisted domain concepts. `Issue` maps to `AnalysisIssue` and `analysis_issue`; the remaining concepts map to their corresponding analysis entities. Evidence offsets are half-open Unicode code-point positions in one sealed segment. The many-to-many evidence links use the join tables in the analysis ERD, and a saved revision groups these objects. Cardinalities describe storage; validation imposes further source-support rules.

```mermaid
classDiagram
    class Issue {
      UUID id
      UUID firstRevisionId
      String firstLabel
    }
    class IssueMention {
      UUID id
      UUID revisionId
      UUID issueId
      String localLabel
      String name
      String priorLabel
    }
    class Development {
      UUID id
      UUID revisionId
      String description
      FindingKind kind
      Status status
    }
    class DevelopmentDate {
      UUID id
      Role role
      Precision precision
      String start
      String end
      boolean approximate
    }
    class EvidenceSpan {
      UUID id
      UUID revisionId
      UUID documentId
      UUID versionId
      UUID preparationId
      String profileFingerprint
      UUID segmentId
      int start
      int end
      String text
      int unitOrdinal
      int segmentOrdinal
      String locatorJson
    }
    class Association {
      UUID id
      UUID revisionId
      UUID developmentId
      UUID issueId
      Basis basis
    }
    Issue "1" -- "0..*" IssueMention : named in revision
    Issue "1" -- "0..*" Association : linked matter
    Development "1" -- "0..*" Association : issue links
    Development "1" *-- "0..*" DevelopmentDate : date claims
    Development "0..*" -- "0..*" EvidenceSpan : development_evidence
    Association "0..*" -- "0..*" EvidenceSpan : association_evidence
```

[PNG](images/LocalCivicIssueTracker_findings_model_v1.0_2026-12-09.png) | [SVG](findings-model.svg) | [Explanation and sources](README.md#findings-model)
