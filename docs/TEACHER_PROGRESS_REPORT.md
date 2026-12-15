# Public Service Reporting System — Progress Report

**Prepared:** 14 December 2026
**Confirmed hand-in date:** 11 January 2027, as confirmed by Trevor on 14 December 2026. This supersedes the earlier 24 December target.

## Aim

Residents can report a public-service issue with a description, landmark, and confirmed coordinates, then follow its status. Authority staff can review reports assigned to their service desk, view submitted photo evidence, and record status updates. A restricted local superadmin can manage demo desks and staff accounts.

## Work completed

- Built a Java 21 / Spring Boot backend with MySQL, Flyway, session authentication, CSRF protection, and role-based authorization.
- Built an Angular interface for resident registration and sign-in, report submission and tracking, authority report queue and status workflow, and local account administration.
- Added category-based routing to in-app demo service desks, report status history, location-source recording, and paginated authority queue filters.
- Added optional single JPEG/PNG photo upload (5 MiB maximum), local preview, retry feedback, orientation correction, metadata stripping, and owner/assigned-authority photo reads. Photo files are stored outside the repository.
- Added a local-only superadmin role for listing demo service desks and creating/listing authority staff. It has no report or photo access.
- Documented setup, project scope, design direction, and a local demonstration walkthrough.

## Verification evidence

| Area | Verified evidence | Still unverified |
|---|---|---|
| Database and startup | On 15 December, Flyway validated V1–V4 against local MySQL and reported schema version 4 up to date; Hibernate validation passed and backend health returned OK. | Fresh-database setup. |
| Automated checks | Backend suite passed 56 tests using H2 with Flyway disabled; Angular production build passed, including after the latest photo sizing adjustment. | MySQL-specific migration behavior and complete live authorization behavior. |
| Resident | Registration/sign-in and report creation/listing were previously checked. Earlier checks showed a second resident could not read another resident's history and a resident could not access the authority queue. | Mobile form review, resident photo retrieval, upload retry, and invalid-file cases. |
| Authority staff | Browser screenshots confirmed staff sign-in, assigned queue, a status change, and an uploaded photo preview in the authority queue. The screenshot displayed the metadata-removal notice. | Cross-authority denial, full status/history/filter behavior, and all photo error cases. |
| Superadmin | Implementation, V4 MySQL schema, automated role-boundary tests, and one local account row exist. | Superadmin sign-in and the account-administration screen in the browser. |

Automated tests do not replace browser or MySQL checks. No passwords, tokens, report references, or personal data are included in this report.

## Demonstration path

1. Sign in as a resident and submit a synthetic service issue with a landmark and confirmed coordinates; optionally attach a permitted photo.
2. Open **My reports** to show the report and its status history.
3. Sign in as staff for the matching demo service desk. Show the assigned report, coordinates, location source, and photo preview; record an allowed status update and note.
4. Sign in again as the resident and show the update in **My reports**.
5. If account provisioning is part of the presentation, sign in as the local superadmin and show service desks and staff-account setup. This account must not show reports or photos.

See [LOCAL_DEMO_RUNBOOK.md](LOCAL_DEMO_RUNBOOK.md) for start commands and fuller steps.

## Remaining work and risks

- Sign in with the existing local superadmin and exercise the account panel; verify the role cannot access report data through the live app.
- Check cross-authority denial, independent sessions, CSRF failure behavior, upload retry/invalid images, and resident photo retrieval through the UI or a targeted API check.
- Review narrow mobile layouts and complete a fresh local setup and demo rehearsal.
- Confirm the category-to-demo-desk mapping, pilot area, provisional status rules, data retention/reset expectations, title rule, and revised feature-freeze date with the supervisor.
- The hand-in date is 11 January 2027. Keep the scope focused and avoid new features until the core flow is checked.

## Questions for supervisor review

- Is Arusha City Council an acceptable pilot area, and are roads, water, and electricity appropriate first categories?
- Is routing to clearly labeled in-app demo service desks acceptable for the project demonstration?
- Is the current status progression and rejection policy appropriate?
- What retention/deletion rule should be applied if real submissions are ever considered?
- Which project decisions should be confirmed before feature freeze?

## Architecture in one sentence

Angular sends a request to a Spring controller; the service checks identity, authorization, and project rules; repositories read or update MySQL; the controller returns a safe response DTO. Photo bytes use a separate private storage service, and the API checks report ownership or authority assignment before serving them.

The detailed implementation log is in [PROGRESS.md](PROGRESS.md), the scope baseline is [PROJECT_BLUEPRINT.md](../PROJECT_BLUEPRINT.md), and Copilot guidance is in [copilot-instructions.md](../.github/copilot-instructions.md).
