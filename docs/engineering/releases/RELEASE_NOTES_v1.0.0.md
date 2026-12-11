# Release notes for v1.0.0

Release 1 is a bounded, read-only collection of San Bernardino City Council records and generated findings. Records retains originals, prepares the selected inputs and preserves evidence locations. Analysis saves findings; the coordinator publishes a complete run; public pages and keyword search use that publication.

## Baseline and publication

Kazim tags the merge commit of the closeout pull request on `main` as `v1.0.0`. Application code is unchanged from `e833415d719a9f5856db238da8b37861730776e1`, the presentation baseline.

Publication `b12426cf-1757-31dc-9673-a00921a54d7c` was published on November 30, 2026, Pacific. It covers January 15 to February 18, 2026, with 10 listings, 6 analyzed and 4 explicitly skipped. Its 281 retained versions comprise 70 analysis inputs and 211 retained-only versions. No issue continues across meetings; all 26 issues remain within one meeting under the approved fallback. [Verification results](../verification/VERIFICATION_SUMMARY.md#results) give the run evidence and its limits.

## Team-held data export

The team holds the export outside Git. It contains unpublished revisions and abandoned-run metadata as well as the published collection. Readers must use the manifest to select the published revisions. It is not a public data download or a complete processing-runtime backup.

Table 1. Export files. `SHA256SUMS` identifies the expected SHA-256 of each package file; it is the authority for file integrity, while `RESTORE_CHECK.json` records the separate restore check.

| File | Purpose |
| --- | --- |
| `records.dump`, `analysis.dump`, `coordinator.dump` | Custom-format, data-only PostgreSQL exports |
| `records-storage.zip` | Retained originals with the `originals/` directory preserved |
| `README.md` | Package-specific restore instructions |
| `SHA256SUMS` | SHA-256 checksums for the package files |
| `source-metadata.json` | Migration versions, checksums and application-table counts |
| `originals-inventory.json` | Retained-file inventory and hashes |
| `RESTORE_CHECK.json` | Recorded clean-database restore results |
| `PACKAGE_CHECKS.json` | Packaging and exclusion checks; confirm it is included in the delivered copy |

The dumps exclude migration-history rows, roles, ownership changes and privileges. The restore uses `--no-owner --no-privileges` because archive metadata can retain source role names. The package excludes service credentials, analysis attempts, OCR scratch, Records captures and prepared-file directories. It supports reads from the restored database and originals. Search rebuilds its derived index from the owners instead of restoring a search dump.

## Restore a read-only copy

These instructions adapt the team-held export README to the application baseline above. Use a new PostgreSQL 18.6 database and fresh roles. Never load this data over a running processing dataset. The following PowerShell commands are instructions, not commands run while preparing these notes.

### Check the package and create the database

Run from the repository root in PowerShell 7. Select the export directory supplied by the team and verify every entry in its checksum file before loading anything.

```powershell
$Export = (Resolve-Path (Read-Host 'Export directory')).Path
foreach ($line in Get-Content (Join-Path $Export 'SHA256SUMS')) {
    if ($line -notmatch '^([0-9a-fA-F]{64})\s+(.+)$') { throw 'Invalid checksum entry' }
    $expected = $Matches[1]
    $packageFile = Join-Path $Export $Matches[2]
    if ((Get-FileHash -Algorithm SHA256 -LiteralPath $packageFile).Hash -ine $expected) {
        throw 'Package checksum mismatch'
    }
}
$Container = 'lcit-release-copy'
$Database = 'lcit_release_copy'
$DbPort = 55433
$env:POSTGRES_PASSWORD = Read-Host 'New database administrator password' -MaskInput
docker run --detach --name $Container --env POSTGRES_PASSWORD `
    --env "POSTGRES_DB=$Database" -p "127.0.0.1:${DbPort}:5432" postgres:18.6
Remove-Item Env:POSTGRES_PASSWORD
if ($LASTEXITCODE -ne 0) { throw 'New copy container could not start' }
docker exec $Container pg_isready -h 127.0.0.1 -U postgres -d $Database
```

Wait for the TCP readiness check to succeed before continuing. Change the example port if it is occupied. Keep the container and its storage while using the copy.

### Create roles and empty schemas

Run each bootstrap against the fresh database with credentials you choose. The commands prompt for passwords; none are supplied by the repository.

```powershell
$Roles = @{}
foreach ($schema in 'records', 'analysis', 'coordinator') {
    $Roles[$schema] = @{
        MigrationUser = "copy_${schema}_migrator"
        RuntimeUser = "copy_${schema}_runtime"
        MigrationPassword = Read-Host "$schema migration password" -MaskInput
        RuntimePassword = Read-Host "$schema runtime password" -MaskInput
    }
    $role = $Roles[$schema]
    Get-Content "infra/postgres/$schema-bootstrap.sql" -Raw | `
        docker exec -i $Container psql -U postgres -d $Database -v ON_ERROR_STOP=1 `
        -v "migration_role=$($role.MigrationUser)" `
        -v "migration_password=$($role.MigrationPassword)" `
        -v "runtime_role=$($role.RuntimeUser)" `
        -v "runtime_password=$($role.RuntimePassword)"
    if ($LASTEXITCODE -ne 0) { throw "$schema bootstrap failed" }
}
mvn --batch-mode --no-transfer-progress -DskipTests package
if ($LASTEXITCODE -ne 0) { throw 'Java packaging failed' }
```

The build needs JDK 25 and Maven 3.10.0. [Development setup](../../development/README.md) describes the full build and service launch commands. Packaging with `-DskipTests` is not a new test result.

Configure and start Records, analysis and coordinator once each, then stop them after their startup logs report success. Flyway must create the empty tables before the data import. Use each schema's own runtime and migration credentials.

Table 2. Copy-service settings. `<PREFIX>` means `RECORDS`, `ANALYSIS` or `COORDINATOR`. The values refer to the new copy, never the processing database.

| Setting | Value |
| --- | --- |
| `<PREFIX>_DB_URL` | `jdbc:postgresql://127.0.0.1:55433/lcit_release_copy`, adjusted to the chosen port/database |
| `<PREFIX>_DB_USER`, `<PREFIX>_DB_PASSWORD` | Fresh schema runtime role and password |
| `<PREFIX>_MIGRATION_USER`, `<PREFIX>_MIGRATION_PASSWORD` | Fresh schema migration role and password |
| `RECORDS_STORAGE_ROOT` | Root where the originals ZIP will be extracted |
| `ANALYSIS_STORAGE_ROOT` | A separate empty storage directory |
| `ANALYSIS_WORKER_ENABLED` | `false` |
| `COORDINATOR_DRIVER_ENABLED`, `COORDINATOR_PUBLISH_AUTOMATIC` | `false` |
| `COORDINATOR_MAX_MEETINGS` | `10`, required at startup even with the driver off |
| `SERVER_PORT` | A separate unused port for each copy service |

Use these command-line overrides so environment settings cannot start processing. Run each service with its own configured environment, bind it to loopback, wait for startup, then stop that process before the import.

```powershell
java -jar services/records-service/target/records-service-0.1.0-SNAPSHOT.jar `
    --server.address=127.0.0.1 --records.operations.worker-enabled=false
java -jar services/analysis-service/target/analysis-service-0.1.0-SNAPSHOT.jar `
    --server.address=127.0.0.1 --analysis.operations.worker-enabled=false
java -jar services/pipeline-coordinator-service/target/pipeline-coordinator-service-0.1.0-SNAPSHOT.jar `
    --server.address=127.0.0.1 --coordinator.driver.enabled=false --coordinator.publish.automatic=false
```

Table 3. Required owner schema versions, copied from the export metadata. Compare every successful migration checksum as well as the final version before loading data. These numbers are versions, not table counts.

| Schema | Flyway version |
| --- | --- |
| Records | 8 |
| Analysis | 2 |
| Coordinator | 5 |

```powershell
foreach ($schema in 'records', 'analysis', 'coordinator') {
    docker exec $Container psql -U postgres -d $Database -c `
        "SELECT version, checksum, success FROM $schema.flyway_schema_history WHERE version IS NOT NULL ORDER BY installed_rank;"
    if ($LASTEXITCODE -ne 0) { throw 'Migration inspection failed' }
}
```

Stop if the migration version, success state or checksum differs from `source-metadata.json`. This release does not remove or replace Flyway's schema-history tables.

### Load data and originals

All three copy services must be stopped. Only in the fresh, empty copy, remove Flyway's singleton seed rows so the dumps can restore their saved values. Then restore as the database superuser with triggers disabled for the transaction.

```powershell
docker exec $Container psql -U postgres -d $Database -v ON_ERROR_STOP=1 -c `
    'TRUNCATE records.operation_slot, analysis.operation_slot, coordinator.current_publication, coordinator.run_slot;'
if ($LASTEXITCODE -ne 0) { throw 'Fresh-copy singleton cleanup failed' }
foreach ($schema in 'records', 'analysis', 'coordinator') {
    docker cp (Join-Path $Export "$schema.dump") "${Container}:/tmp/$schema.dump"
    if ($LASTEXITCODE -ne 0) { throw 'Dump copy failed' }
    docker exec $Container pg_restore --username=postgres "--dbname=$Database" `
        --data-only --no-owner --no-privileges --disable-triggers --exit-on-error `
        --single-transaction "/tmp/$schema.dump"
    if ($LASTEXITCODE -ne 0) { throw "$schema restore failed" }
}
$Storage = Join-Path $Export 'restored-records-storage'
Expand-Archive -LiteralPath (Join-Path $Export 'records-storage.zip') -DestinationPath $Storage
```

Set `RECORDS_STORAGE_ROOT` to `$Storage`, not its `originals` child. Records adds that child to the stored keys. Records' sealed-content triggers refuse these inserted rows without the restore override; the schemas also contain circular foreign keys. `pg_restore` re-enables triggers when it finishes. Never disable them on the live processing dataset.

### Restart and check reads

Restart the three services with the same copy configuration and processing overrides. No OCR service or model runtime is needed. Create your own HTTP read identity using the owner guides, separately from the database roles. Configure its bcrypt hash under `records.security.callers`, `analysis.security.callers` and `coordinator.security.publication-readers` as appropriate.

Check the following with the corresponding HTTP read identity.

1. Coordinator `GET /internal/v1/publications/current` must return publication `b12426cf-1757-31dc-9673-a00921a54d7c`, ten meetings and coverage January 15 to February 18, 2026.
2. Analysis `GET /internal/v1/meeting-analyses/dc769767-e16e-4b0f-a8af-af81a942a405` must return the saved revision for meeting `1403`.
3. Records `GET /internal/v1/document-versions/6c0e91c0-d39e-4c14-ba2d-e2b9014f6042` must return metadata for a version cited by that revision.

The original clean restore matched all 43 application-table row counts, migration versions and checksums, re-enabled triggers and served the manifest and revision. That recorded result is in `RESTORE_CHECK.json`; preparing these notes did not run another restore.

For the public application, configure analysis's owner read credentials and URLs using [public page reads](../../development/PUBLIC_READS.md). Provision the search schema separately with `infra/postgres/search-bootstrap.sql`, including `unaccent`, and follow [Search](../../development/SEARCH.md) to configure its owner identities and enable exactly one indexer. Search has no dump in this package; wait for its complete publication index before checking results. The [frontend guide](../../../frontend/README.md) and [API routing](../../../infra/api-routing/README.md) describe live browser configuration.

## Verification, limitations and technical debt

The final evidence records 515 Java test cases, 509 passed and 6 skipped, in CI. The skipped cases require private development inputs. Michael's frontend and end-to-end results are attributed to him in the [verification summary](../verification/VERIFICATION_SUMMARY.md), which also describes the threat controls and what was not checked.

Cross-meeting linking failed. Retained-only originals are not searched as analyzed full text. Re-analysis, scheduling and correction propagation remain deferred. Owner-side publication membership checks, source-support evaluation, reviewed V-02 queries, frontend CI and broader accessibility/load checks remain open. The raw publication timestamp on record pages remains a known defect, as do the other interface and operational findings in the [known-defect table](../verification/VERIFICATION_SUMMARY.md#known-defects-and-technical-debt). The approximately 60 ms authenticated-request delay reported by Michael has no established cause.

## Final deliverables

The [final report](LocalCivicIssueTracker_FinalReport_v1.0.pdf), its [DOCX source](LocalCivicIssueTracker_FinalReport_v1.0.docx) and the [presentation deck](LocalCivicIssueTracker_FinalPresentation.pdf) are in this directory and listed in the [dossier index](../README.md). The demo recording is team-held and not committed. The report carries the team's results, limitations and lessons, while this file records the software/data baseline and restore procedure.