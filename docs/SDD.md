# Public Service Reporting System — Software Design Document

## Architecture

The Angular client calls a Spring Boot JSON API through the development proxy.
Spring Security manages session authentication, CSRF and role checks. Services
apply ownership and service-desk restrictions before repositories access MySQL.
Flyway manages schema versions. Evidence and announcement images live in private
filesystem directories and are served through controlled endpoints.

## Components

| Component | Responsibility |
|---|---|
| Angular app | Sign-in, resident forms, officer queue, administration, preferences and accessible feedback |
| Authentication controllers and security filters | Sessions, CSRF, role checks, account state and login throttling |
| Report services | Validation, category routing, idempotency and status transitions |
| Photo services | Validate and re-encode images, strip metadata and control retrieval |
| Administration services | Staff provisioning, announcement management and audit events |
| Repositories and Flyway | Persistent records and versioned schema changes |

## Data relationships

Residents own reports. Each report is routed to an authority and has zero or more
status-history entries. Authority staff belong to an authority. A report may
have a photo stored separately. System administrators manage staff and
announcements. Administrative audit entries identify the actor and target.
Recovery records store a code hash and expiry for a principal.

| Data | Purpose |
|---|---|
| Report | Public reference, category, location, description, owner, authority, status and optional request key |
| Status history | Status change, note and timestamp |
| Staff account | Login identity, password hash, authority, active flag and session version |
| Admin audit | Actor, action, target ID and time |
| Recovery | Principal, code hash and expiry |
| Announcement | Published content and associated credited image files |

## Workflows

1. A resident signs in, enters report details, confirms location and consent,
   then submits. The service routes the report and returns its reference.
2. If evidence is selected, the client uploads it separately. The server
   validates and re-encodes it before storing it privately.
3. An officer opens the assigned queue, reviews evidence and records an allowed
   status change. The resident sees the resulting history.
4. An administrator manages staff and announcements. Changes produce audit
   events. Account deactivation invalidates existing staff sessions.
5. An account holder can generate a one-use recovery code after confirming the
   current password. The code is stored hashed and expires.

## Interfaces and access

Authentication is under /api/auth. Resident reports are under
/api/resident/reports, officer reports under /api/authority/reports, and
administration under /api/admin. The client obtains a CSRF token before writes.
Photo endpoints enforce the same ownership or authority checks as reports.
Login throttling is local to one backend process and needs a shared solution
for multiple instances.

## Deployment and maintenance

Run the frontend and backend locally with MySQL. Configure secrets outside
source control and use private image directories. See OPERATIONS.md for
backup, migration and recovery procedures. Automated tests use an isolated
in-memory database and do not replace a MySQL migration rehearsal.

## Open decisions

Confirm the pilot boundary, authority mapping, retention and deletion policy,
and whether officers need individual case assignments. External integrations,
notifications and multi-instance deployment are outside the current design.
