# V3 backup and disposable-copy rehearsal plan

**Status (2026-12-07):** V3 passed on two isolated rehearsal schemas, including
a three-report/two-history synthetic legacy backfill. The admin replica-status
check returned zero rows. V3 was then applied to the original database through
normal Spring Boot startup: Flyway validated and recorded V3, Hibernate schema
validation passed, Tomcat started on port 8080, and `/api/health` returned OK.
The original had zero reports before migration, so no pre-existing production
reports were backfilled. The local resident/staff report workflows still need
end-to-end testing.

**Authorization update (2026-12-07):** Trevor has since authorized the work
needed to review the backup, complete the disposable-copy rehearsal, apply V3
to the original, and start the backend if every documented safety check passes.
Do not ask him to repeat that approval for each planned step. This does not
authorize overwriting or deleting the original, inventing legacy data, or
continuing after any mismatch or unclear target. Stop on a failed check and
explain the specific issue before taking a different recovery action.
Any later sentence below that asks for another approval for a step in this
sequence is superseded by this update. A failed gate still requires pausing for
review before any new recovery operation.

**Additional backfill-copy approval (2026-12-07):** Trevor also approved one
additional empty disposable schema and a separate account limited to that
schema, solely to test V3 backfill using synthetic legacy rows. The schema and
account were created, the verified pre-V3 backup was restored into it, and the
synthetic backfill rehearsal passed. The account can access only its own
schema. No password is included in this plan.

V3 is [the draft report metadata migration](../backend/src/main/resources/db/migration/V3__add_report_metadata.sql).
The [backend guide](../backend/README.md) explains why normal startup is unsafe
while it is pending.

## 1. Environment and isolation assumptions

- Target MySQL Community Server **8.4**, matching Trevor's previously reported
  local setup. Confirm the exact server and client versions at preflight; do not
  assume the current server is the previously checked instance.
- The configured original is `public_service_reporting` on `localhost:3306`
  in the dev profile. Confirm the actual host, port, server identity, selected
  database and connection settings privately. V1 and V2 are reported applied;
  this plan requires confirming them. V3 is expected to be pending.
- Use a local, non-production instance with InnoDB tables and no active
  replication or other writers. Check binary logging, GTID and replication
  configuration; stop for review if replication or an unfamiliar setup exists.
  V3 uses `RANDOM_BYTES()` and warns about statement-based replication.
- Reserve two **new, empty, distinctly named** disposable schemas on the same
  compatible server: one restore-verification copy and one V3 rehearsal copy.
  Confirm neither name is the original nor an existing schema. Creating them,
  accounts, or grants requires separate approval. Use synthetic demo data only;
  stop and discuss privacy if real data is present.
- Use a read-only account for the original and a separate rehearsal account
  that can write **only** the disposable schemas, including Flyway's history
  table. Confirm the rehearsal account cannot write the original before any
  restore or migration. Do not use the normal app account unless its privileges
  are demonstrably limited to the intended copy. Keep credentials in private
  local configuration or a secure prompt, not commands, documents, logs, or chat.
- Stop the backend, staff-provisioning process, other clients, scheduled jobs
  and any other writers before the snapshot, and keep them stopped until the
  comparison is complete. Confirm no other actor can write. Do not use the
  normal quickstart: it loads the usual configuration and starts Flyway.

## 2. Read-only preflight on the original

After approval for read-only inspection, record the server version, server
identity, database name, relevant settings and time zone privately. Use the same
session time zone for all comparisons, including `TIMESTAMP` values. Check:

1. Flyway schema history has successful V1 and V2 entries matching the local
   migration files and no failed, unexpected or already-applied V3 entry. Use
   Flyway validation only after confirming its target and that the operation
   is read-only. Stop on a mismatch; never edit V1/V2 or repair history to make
   the check pass.
2. The V1/V2 tables and existing keys match the expected schema. Verify
   `report` has no V3 metadata columns and `report_status_history` has no
   `changed_by_staff_id`. Stop if any V3 objects already exist or the schema
   differs unexpectedly. Check for cross-schema foreign keys, views, triggers,
   routines and events; stop and review the backup and isolation method if any
   unexpected objects exist.
3. Record counts for each table, including `flyway_schema_history`, and check
   orphaned resident/authority/report/history/staff relationships. Count reports
   with null or incomplete coordinate pairs and history entries with nullable
   legacy actors; these can be legitimate legacy data and must be preserved, not
   “fixed” during migration. Do not print report text, coordinates, password
   hashes or personal data in the shared results.
4. Privately capture the complete pre-migration schema definitions and a
   comparison baseline for all existing rows and columns, including report
   `updated_at` and history attribution. Use aggregate mismatch counts or
   private checksums; counts alone cannot prove row contents are unchanged.
   Secure any fingerprints as potentially sensitive. Check available disk
   space and backup/restore privileges before proceeding.

**Pass:** expected server and V1/V2 state, no V3 remnants or unexplained schema
objects, and a way to compare all existing data. **Stop:** any uncertainty,
failed history, unexpected schema or active writer.

For the current restore-copy investigation, [V3_RESTORE_DIAGNOSTIC.sql](V3_RESTORE_DIAGNOSTIC.sql)
compares table counts, column/index/foreign-key metadata, and table checksums
without displaying row values. It is read-only; `CHECKSUM TABLE` reads the
tables and takes a read lock on InnoDB tables, so keep application writers
stopped while it runs.

## 3. Backup and restore verification

After separate approval, take one logical backup of the entire original schema,
including all application tables and `flyway_schema_history`. With writers
stopped and all tables confirmed InnoDB, use the MySQL 8.4 `mysqldump` client
for one named database and a consistent `--single-transaction` snapshot.
Review options for the actual server first: use `--no-tablespaces`,
`--set-gtid-purged=OFF`, `--skip-add-drop-table` and `--skip-add-locks`;
do not use `--databases` or `--all-databases`, so the dump should not select
or create the original database on restore. Do not proceed if unexpected
objects or replication settings make this scoped dump inappropriate.

Write to a **new**, private file outside the repository with restrictive file
permissions; do not overwrite an existing backup. The dump contains account
hashes and report data and must not be committed or shared. Check the dump
process's exit status and errors, and inspect its contents privately for
unexpected database-selection, schema-qualified, destructive or privileged
statements. An incomplete dump is not a backup.

After separate approval, restore that exact backup into the empty
restore-verification schema using the restricted disposable-schema account.
Explicitly select the copy as the restore target. Stop if the dump or account
could direct writes elsewhere. Verify the restore succeeded and compare:

- all table definitions, indexes, foreign keys, Flyway history and row counts;
- every existing row and column against the preflight baseline, using
  null-safe comparisons and the same session time zone; and
- legacy report timestamps, incomplete locations and history attribution.

**Pass:** zero schema or row-content mismatches and a clean restore. An empty
report table is acceptable, but does not exercise report backfill. **Stop:** a
failed restore, unexpected object, missing row or mismatch. Keep the original
backup unchanged and protected; do not treat a file's existence as proof that
it can be restored.

## 4. Rehearse V3 on the separate copy

After Trevor reviews the restore result and separately approves rehearsal:

1. Restore the **same verified backup** into the second empty disposable schema.
   Repeat the schema, history and data comparisons before migration. Keep the
   restore-verification copy unchanged as the pre-V3 comparison baseline.
2. Review and agree the exact Flyway runner and its version/configuration before
   use. It must use this project's migration files and MySQL driver, target
   only the rehearsal schema, and authenticate as the restricted rehearsal
   account. Independently confirm the effective JDBC URL, selected database,
   account privileges and V1/V2 checksums immediately before migration. If the
   runner would use the original datasource, stop. Do not use the quickstart.
   If a build, a runner installation or backend startup is needed, obtain
   separate approval first. Backend startup may run additional initialization;
   distinguish an application startup failure from Flyway's migration result.
3. Confirm Flyway reports V1/V2 successful and V3 pending on the copy, then
   apply V3 once **only to that copy**. Record safe success/failure details
   privately; do not expose connection secrets or report contents.
4. Compare the migrated copy with the untouched restore-verification copy.
   Existing rows, legacy values, report `updated_at`, history and null/incomplete
   locations must remain unchanged. Every pre-existing report must have one
   non-null, unique, exactly 32-character lowercase hexadecimal reference.
   Existing reports' new consent, pilot-area and capture-time fields and
   existing history's new staff-actor field must remain null. Check the new
   column types, nullability, format check, unique index and staff foreign key,
   including `ON DELETE RESTRICT`; check V3 is recorded successfully by Flyway.
5. On the rehearsal copy **only**, after the baseline comparison, use
   synthetic rows if necessary to exercise rejection of null, malformed,
   uppercase, short and duplicate references, plus an invalid staff foreign
   key. Each invalid write must fail visibly without changing the existing row.
   Test the valid format as well. If there are no pre-existing reports, add
   synthetic legacy rows to a separately restored pre-V3 copy and repeat the
   migration to exercise backfill and timestamp preservation; do not describe
   an empty-table run as a backfill test. A session-scoped temporary-table
   check of the `RANDOM_BYTES(16)` expression and `updated_at = updated_at` was
   completed, but it does not replace this migration-level test. This
   migration-level test has now passed in the separately approved
   `public_service_reporting_v3_backfill_check` schema; three synthetic legacy
   reports each received a valid unique reference, their old fields/timestamps
   remained unchanged, and new metadata remained null. Do not reuse or overwrite
   the restore-verification baseline. Constraint tests do
   not prove the application's reference-collision retry or transaction
   rollback.
6. Recompare the original's complete schema and existing row contents against
   the preflight baseline using the read-only account, including Flyway history.
   Expect zero differences and no V3 columns or history entry. Verify the
   rehearsal account's grants and the runner's recorded target also show it
   could not write the original. Counts alone are insufficient; an independent
   audit or evidence that other writers stayed stopped is needed to rule out
   transient changes that were later reversed.

**Pass:** all comparisons and rejection checks succeed, V3 is successful on
the copy, and the original remains at its preflight state. **Stop:** any failed
check, unclear target, migration error or unexpected application behavior. Do
not mark the original migration or resident API verified from this rehearsal.

## 5. Failure and recovery choices

MySQL DDL can commit independently: a failed V3 may leave columns, data updates,
constraints or a Flyway history state partially applied. Do not assume a
rollback removed them. Stop writers and startup; preserve the error and inspect
the actual schema and Flyway history read-only. The failure might be a collision,
permissions problem, unsupported expression or another cause; do not guess.

- **Disposable copy:** leave it isolated for diagnosis. With separate approval,
  abandon it and restore a fresh copy from the verified backup after the cause
  is understood. Do not repeatedly migrate the partial copy.
- **Original, if a later separately approved application fails:** keep it
  offline, preserve evidence and confirm the verified backup remains usable.
  Discuss restoring the pre-V3 backup into a **new** clean schema and verifying
  it before any separately approved switch, or a carefully reviewed
  forward-recovery plan based on the actual partial state. Restoring to the
  original or switching schemas can lose changes made since the backup; identify
  and resolve those changes first. Do not overwrite or drop the original
  automatically.
- Flyway `repair` changes schema history but does **not** remove objects left by
  a failed migration, and can realign checksums. Never run repair, reset, drop,
  manual cleanup, or another migration without Trevor's explicit approval and
  a reviewed target-specific recovery plan. Do not edit applied V1/V2.

## Current review checkpoint

The restore comparison and both isolated V3 rehearsals passed. The legacy-row
rehearsal preserved three synthetic reports' checked existing values and
timestamps and two history entries' original actor attribution; the new
metadata stayed null for legacy rows. The admin `SHOW REPLICA STATUS` check
returned zero rows. The original's final preflight matched the baseline and
showed InnoDB tables, row-based binary logging, GTID off, no extra database
objects, and an application account limited to that database.

V3 has now been applied successfully to the original. Flyway validated all
three migrations and recorded version 3; Hibernate schema validation passed;
Tomcat started on port 8080; `GET /api/health` returned OK. The original still
has zero reports/history rows. The Angular dev server is running on port 4200
and its API health proxy works. Do not describe resident submission, staff
workflows, or authorization as end-to-end verified yet; those need manual UI
testing. Do not commit unless Trevor asks.

References: [MySQL 8.4 mysqldump](https://dev.mysql.com/doc/refman/8.4/en/mysqldump.html),
[MySQL implicit commits](https://dev.mysql.com/doc/refman/8.4/en/implicit-commit.html),
and [Flyway repair](https://documentation.red-gate.com/flyway/reference/commands/repair).
