# Pipeline coordinator service

Java package: `org.civictracker.coordinator`.

The coordinator owns durable bounded runs, prepares meetings before chronological analysis, reconciles owner operations and publishes checked manifests through one current-publication pointer. The APIs in [coordinator runs](../../docs/development/COORDINATOR_RUNS.md) support retry, skip with a reason, abandon and publish, with the driver and automatic publishing disabled by default. It does not use Spring Batch, and owner recovery stays with [analysis operations](../../docs/development/ANALYSIS_OPERATIONS.md) and Records while [public page reads](../../docs/development/PUBLIC_READS.md) use the published manifest.
