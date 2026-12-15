# Backend: Public Service Reporting System

The local Java 21/Spring Boot API includes resident and authority-staff authentication, resident reports, authority queue/status/history operations, private photo upload and reads, and a narrowly scoped local superadmin API. On 15 December, Flyway validated V1–V4 against local MySQL and reported schema version 4 up to date; Hibernate validated the mappings and Spring Boot started. A count-only query confirmed one local superadmin row; the sign-in and administration screen have not yet been verified. Trevor has manually confirmed resident report create/list and history ownership cases, authority-staff sign-in and queue access, a status change, and an authority photo preview. Cross-authority denial, authority history/filter/pagination behavior, photo retrieval/edge cases, and the superadmin live workflow remain to be checked. The interface does not contact public agencies.

## Local startup

Ensure Java 21, Maven, MySQL, the local database and database user are available. Keep `DB_PASSWORD` in the ignored `~/.env.local` file as described in [the quickstart](../QUICKSTART.md). From the repository root:

```bash
bash backend/quickstart.sh
```

Flyway automatically applies pending migrations at startup. V1–V4 have been applied to the local database and V4 was confirmed during startup on 15 December. Never edit an applied migration or reset the database as a workaround. Review any future migration before startup. The private staff-provisioning command was confirmed against MySQL on 2026-12-09.

V3 passed on two isolated rehearsal schemas, including a synthetic legacy-row backfill. After the safety checks passed, normal Spring Boot startup applied V3 to the original database. Flyway validated V1–V3 and Hibernate schema validation passed; `GET /api/health` returned OK. See the [V3 backup, recovery, and rehearsal plan](../docs/V3_REHEARSAL_PLAN.md) for the migration evidence.

The quickstart builds without running tests. Stop the application with Ctrl+C. `GET /api/health` is public and returns basic status.

## Authentication

- `GET /api/auth/csrf` creates an `XSRF-TOKEN` cookie. Send its value in the `X-XSRF-TOKEN` header for every POST, including register, login and logout.
- `POST /api/auth/register` accepts `phoneNumber`, `password` and optional `fullName`. Phone numbers contain digits and an optional leading `+`, at most 20 characters. Passwords must be nonblank and at most 72 UTF-8 bytes.
- `POST /api/auth/login` accepts `username` (resident phone or staff username) and `password`. Failure messages do not distinguish a missing account from a wrong password.
- On login, obtain a fresh CSRF cookie with `GET /api/auth/csrf`. The `JSESSIONID` session cookie is HttpOnly; only the CSRF cookie is readable by JavaScript.
- `GET /api/auth/me` (also `/api/auth/whoami`) returns the current identity. `POST /api/auth/logout` invalidates the session and returns 204. Obtain another CSRF cookie before a subsequent login.
- Spring CORS allows the Angular development origin `http://localhost:4200` with credentials. Angular's automatic XSRF header is intended for same-origin requests, so use a same-origin development proxy for the simplest setup. A direct cross-origin browser cookie/CSRF flow has not been verified and needs explicit Angular integration.

Residents and authority staff are the two report-workflow roles. A third development-only `ROLE_SUPERADMIN` is limited to account administration; it cannot access report or photo APIs. Neither registration nor login accepts a role or authority chosen by the browser. Spring method security protects `/api/resident/**`, `/api/authority/**`, and `/api/admin/**`; report services scope reads/updates using the authenticated identity. Trevor has manually confirmed resident ownership denial cases and the resident-to-authority 403. Authority staff login, queue loading, one status change, and photo display are also confirmed. Cross-authority denial, history/filter/pagination behavior, and the superadmin role boundary still need live verification.

The provisional demo contract uses uppercase report statuses in API requests and responses, with lowercase database values. Resident and authority response DTOs convert non-null statuses to uppercase; a legacy null remains null. The mapping has automated coverage, but the status policy still needs teacher review and the staff flow needs live verification.

## Demo service categories

`GET /api/reference/service-categories` returns distinct category codes from the existing demo authority rows, for example `[{"code":"electricity"},{"code":"roads"},{"code":"water"}]`. A signed-in resident or authority-staff session is required. These are proposed demo categories, not an approved routing decision; this endpoint does not submit or route reports.

## Resident report slice (partial live check)

The resident registration/login and report-submission path has been tried through the Angular UI against the local backend. The resident create/list happy path was also manually checked through Postman on 2026-12-09. The owner-history happy path was checked through Postman on 2026-12-09; a second resident received 404 for that history and 200 with an empty own-report list. Authority workflows and cross-authority scoping still need live verification. Automated tests use H2 and do not prove MySQL report behavior or every privacy rule.

`POST /api/resident/reports` requires a resident session and CSRF header. Before submission, the client must show this provisional `demo-v1` notice: "I agree that the description, landmark and confirmed coordinates will be shared with the assigned service authority." The request includes `sharingConsent: true`, `sharingConsentPolicyVersion: "demo-v1"`, `locationConfirmed: true`, category, title, description, landmark, latitude, longitude and `locationSource` (`manual_entry` or `browser_geolocation`). Optional `locationAccuracyM` and `locationCapturedAt` may describe the selected point. Photo fields and server-owned IDs, status and reference are not accepted.

`GET /api/resident/reports/mine?page=0&size=10` returns a page scoped to the signed-in resident. The service records the server time and policy version. `demo-pilot` is a provisional single-area label, not a confirmed boundary; routing uses the existing demo authority category rows and rejects missing or ambiguous matches. This is not a real agency integration. Consent wording, area and mapping remain subject to review.

`GET /api/resident/reports/{publicReference}/history` returns status events only when the report belongs to the signed-in resident. It returns status, broad actor type, note, and event time, but no internal actor IDs. Missing and out-of-scope references both return 404.

Report creation attempts the report and initial history together in a fresh transaction. If MySQL identifies the V3 public-reference unique constraint as the cause of a duplicate, the service rolls back and tries a new reference, up to three attempts. Other database errors are not retried. Creation must not be called inside a larger transaction because each attempt commits independently. This behavior and MySQL constraint-name detection remain unverified.

## Authority report slice (implemented; partially verified)

These endpoints require an authority-staff session and use V3's `changed_by_staff_id` history column. Staff provisioning for the roads authority was confirmed against local MySQL on 2026-12-09. Trevor confirmed staff login, queue loading and a status change through Angular; authority history, filters, pagination and cross-authority isolation remain to be checked live.

`GET /api/authority/reports?page=0&size=10` lists only reports for the signed-in staff account's current authority. Optional `status` uses an uppercase API value (for example `IN_PROGRESS`); optional `serviceCategory` filters by category. The staff ID comes from the authenticated principal, then the service reloads the account to obtain its current authority.

`PATCH /api/authority/reports/{publicReference}/status` requires a CSRF header and a JSON body such as `{"status":"ACKNOWLEDGED","note":"Received for review"}`. The provisional allowed flow is `SUBMITTED → ACKNOWLEDGED → IN_PROGRESS → RESOLVED`; rejection is allowed only from `SUBMITTED` or `ACKNOWLEDGED` and requires a nonblank `note`. `RESOLVED` and `REJECTED` are terminal. The service locks and scopes the report to the staff member's current authority, stores lowercase database statuses, and saves the report and staff-attributed history in one transaction. Invalid input returns 400, an out-of-scope or missing report returns 404, and a disallowed transition returns 409. The policy and code are unverified and remain subject to teacher review.

`GET /api/authority/reports/{publicReference}/history` returns history only when the report is currently assigned to the signed-in staff member's authority. It returns status, broad actor type, note, and event time, but no internal actor IDs. The history endpoint is implemented but has not been verified against a live staff session.

## Private development staff provisioning

If a newer migration is pending, review it before running this command because application startup can apply migrations. In a private local terminal, load the existing database environment and set these environment variables **without placing their values in tracked files or chat**:

- `PSR_STAFF_USERNAME`: starts with a letter; then letters, digits or underscores, at most 100 characters.
- `PSR_STAFF_PASSWORD`: nonblank, at most 72 UTF-8 bytes.
- `PSR_STAFF_FULL_NAME`: nonblank, at most 255 characters.
- `PSR_STAFF_AUTHORITY_ID`: positive ID of an existing demo authority.

In a private Bash terminal, use silent prompts so values are not entered as shell commands:

```bash
set +x
set -a
. "$HOME/.env.local"
set +a
read -rs -p "Staff username: " PSR_STAFF_USERNAME; printf '\n'
read -rs -p "Staff password: " PSR_STAFF_PASSWORD; printf '\n'
read -rs -p "Staff display name: " PSR_STAFF_FULL_NAME; printf '\n'
read -rs -p "Demo authority ID: " PSR_STAFF_AUTHORITY_ID; printf '\n'
export PSR_STAFF_USERNAME PSR_STAFF_PASSWORD PSR_STAFF_FULL_NAME PSR_STAFF_AUTHORITY_ID
java -jar backend/target/public-service-reporting-0.1.0-SNAPSHOT.jar --provision-staff
unset PSR_STAFF_USERNAME PSR_STAFF_PASSWORD PSR_STAFF_FULL_NAME PSR_STAFF_AUTHORITY_ID
```

This explicit command runs without a web server and requires the `dev` profile alone. It uses BCrypt, does not print credentials, and does not change an existing account when repeated for the same authority. A different authority for an existing username is rejected. Unset the staff variables afterwards. Like normal startup, this command can apply pending Flyway migrations; do not run it before migration approval. It was verified against local MySQL on 2026-12-09; Flyway validated V1–V3 and reported the schema up to date. The staff login and authority workflow still need live verification.

## Automated tests

```bash
mvn -f backend/pom.xml test
```

The 2026-12-14 clean run passed **56 tests**, including focused image-storage checks, three role-boundary checks, and cross-role username uniqueness. Tests use test-scoped H2 in memory, Hibernate-created tables and disabled Flyway. They do **not** verify MySQL migration behavior, real servlet-cookie attributes, browser workflow, or image orientation using a camera-produced EXIF fixture. Flyway did validate the live local schema through V4 on 15 December.

## Photo uploads

The resident may attach one JPEG or PNG up to 10 MiB. The backend decodes and re-encodes the image, applies EXIF orientation to the pixels, and does not copy the uploaded metadata. Residents may explicitly request a read of EXIF GPS and must review and confirm the coordinates before submission. Photo bytes are stored outside the Git repository under `~/.local/share/public-service-reporting-system/photos` by default; `PSR_PHOTO_STORAGE_DIR` can override that location. Only generated keys are stored in the report row. Resident photo reads check report ownership; authority reads check the staff account's current authority. There is no public static file route. The UI permits a retry when the report is saved but the separate photo upload fails.

## Local superadmin setup

Trevor approved a third role for the local demo. The superadmin can list configured service desks and create/list authority staff accounts. It cannot access resident reports, status history, coordinates, or photos. No admin account is seeded; one locally provisioned row was confirmed by count on 15 December. V4 has been applied locally and the backend jar was rebuilt on 15 December. Do not provision a duplicate; sign in using the account credentials you chose privately.

```bash
set +x
set -a
. "$HOME/.env.local"
set +a
read -r -p "Superadmin username: " PSR_ADMIN_USERNAME
read -rs -p "Superadmin password: " PSR_ADMIN_PASSWORD; printf '\n'
read -r -p "Superadmin display name: " PSR_ADMIN_FULL_NAME
export PSR_ADMIN_USERNAME PSR_ADMIN_PASSWORD PSR_ADMIN_FULL_NAME
java -jar backend/target/public-service-reporting-0.1.0-SNAPSHOT.jar --provision-superadmin
unset PSR_ADMIN_USERNAME PSR_ADMIN_PASSWORD PSR_ADMIN_FULL_NAME
```

Use a private password and do not paste it into chat or source files. This development-only command applies pending Flyway migrations as part of normal startup, uses BCrypt, and never prints credentials. Sign in at the Angular app with the username/password to open **Account administration**. It will show the three seeded demo service desks and let you create staff accounts for them.

For resident registration, enter the phone as `+` followed by digits only, with no spaces or punctuation (for example, `+255712345678`).
