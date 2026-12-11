# Analysis service

Java package: `org.civictracker.analysis`.

Analysis owns evidence, developments and issues, and saves immutable meeting revisions through durable analyze operations and trial imports with receipt hash checks, described in [analysis operations](../../docs/development/ANALYSIS_OPERATIONS.md). It serves publication-pinned issue, meeting and record pages under `/api/v1`, as described in [public page reads](../../docs/development/PUBLIC_READS.md), while the [coordinator](../../docs/development/COORDINATOR_RUNS.md) controls meeting order and publication. The developer evaluation CLI and offline diagnostics remain available in the [evaluation guide](../../docs/development/MODEL_EVALUATION.md) and [T06 design](../../docs/engineering/design/T06_DESIGN.md), with contract checks that do not establish semantic accuracy.
