# Local operations

## Start and check

Use JDK 21, Maven, MySQL and the Node version supported by the Angular project.
The backend quickstart reads DB_PASSWORD from the private ~/.env.local file.
From the repository root, run `bash backend/quickstart.sh`. In another terminal
run `cd frontend && npm start`. Open http://localhost:4200.

Check the backend with `curl -fsS http://localhost:8080/api/health`.
The frontend proxies API requests to port 8080. If a port is occupied, stop the
old process in its terminal with Ctrl+C before restarting. Avoid running two
instances against the same database and photo directories.

## Back up

Stop the backend before taking a backup so that the database and evidence
files describe the same point in time. Install the MySQL client utilities.
Configure a private MySQL login path interactively with
`mysql_config_editor set --login-path=psr-backup --host=localhost --user=YOUR_BACKUP_USER --password`.
The backup user needs read access to the application database and its triggers
and routines where applicable. Then run
`bash backend/backup-local.sh "$HOME/private-psr-backups"` from the repository
root. The destination must be outside the repository and photo storage.
The script includes the database, report photos and announcement photos when
their directories exist. It records missing directories in the manifest.
Custom storage paths must be supplied using the same PSR_PHOTO_STORAGE_DIR and
PSR_ANNOUNCEMENT_STORAGE_DIR values used by the backend.

Inside the resulting directory, run `sha256sum -c SHA256SUMS`.
Keep backups private and encrypted where appropriate. They contain account
hashes, recovery information and potentially sensitive locations and images.
Choose retention and off-device storage with the project supervisor. Never
commit backups or credentials to Git.

## Rehearse restoration

Use a separate MySQL database and separate photo directories. Verify checksums
first. With an appropriately privileged local account, create a new empty
database with a unique name and import database.sql into that database using
the mysql client. Do not import into the active database. Inspect each archive
with `tar -tzf photos.tar.gz` or `tar -tzf announcements.tar.gz` before extracting
it into its corresponding new directory. Archives may be absent when the
manifest says the source directory was absent.

Point a separate backend process at the restored database using
SPRING_DATASOURCE_URL and, if necessary, SPRING_DATASOURCE_USERNAME and
SPRING_DATASOURCE_PASSWORD. Set both PSR storage variables to the restored
directories. Use an unused server port, for example with SERVER_PORT=8081.
Confirm login, report counts, photo access and announcements using a synthetic
account. Stop the rehearsal process afterwards. Keep the original database
and files untouched. Record the result and any problems before disposing of
the isolated rehearsal resources.

## Migrations and incidents

Flyway applies pending migrations at startup. Back up before upgrading and
review startup logs for migration failures. MySQL DDL can commit implicitly.
If migration fails, stop the backend and inspect Flyway history and the actual
schema. Preserve the original database and backup while diagnosing. Rehearse
recovery in an isolated database before deciding how to recover. Do not run
Flyway repair or edit applied migration files without understanding the failure.

Monitor health, free disk space and application errors. Avoid logging passwords,
recovery codes, photo contents and precise coordinates. A successful health
response alone does not verify report submission or access control. For local
acceptance, verify a synthetic report as a resident and its assigned officer,
and confirm an unrelated officer cannot access it.

## Limits

The local backup utility has a scripted smoke test in the development review.
A real MySQL restore rehearsal, measured load test, retention policy and
institutional incident procedures remain to be completed before any deployment.
