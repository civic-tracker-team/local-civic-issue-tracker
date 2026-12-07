# Analysis service

Java package: `org.civictracker.analysis`.

Analysis owns source evidence, developments, ongoing issues and derived results. Linking, summaries, meeting overviews and issue timelines stay together here.

The implemented T06 path is a developer evaluation CLI. It reads frozen prepared records through an authenticated records client, invokes the local llama.cpp adapter, resolves citations and validates candidates. The JAR also has offline `summarize` diagnostics and a `score` command requiring approved references and review judgments. Normal startup runs the Spring HTTP baseline.

The T06 contract was frozen at `grounded-findings-3`. ADR-0056 adds `grounded-findings-4`, accepting ranges across sections of one document with unchanged prompts and schema. Saved revision-3 trials still import. Production analysis routes, civic-domain persistence, publication and derived views are not implemented. Production model and runtime selection remain open.

Public issue, meeting and record pages are served under `/api/v1` from the pinned publication; see [public page reads](../../docs/development/PUBLIC_READS.md).

See the [evaluation guide](../../docs/development/MODEL_EVALUATION.md) for commands and the [T06 design](../../docs/engineering/design/T06_DESIGN.md) for the contract and known limitations.
