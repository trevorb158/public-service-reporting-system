# Instructions for GitHub Copilot

You are helping a student learn while building the **Public Service Reporting System**. Read `/PROJECT_BLUEPRINT.md` and `/docs/PROGRESS.md` before proposing or editing project code. The blueprint is the current scope baseline; ask the student when it conflicts with a new request.

## Work one task at a time

- **Current UI direction (2026-12-15):** Follow `frontend/UX_GUIDE.md` and the supplied redesign brief: warm ivory, civic emerald and burnt orange, Fraunces display headings and Plus Jakarta Sans interface text. Keep task focused layouts and reduced-motion support.

- Work only on the single GitHub issue or task the student names. Do not scaffold the whole app or add adjacent features.
- Before editing, state the goal, the files you expect to change, and why. Make the smallest useful patch.
- After editing, summarize each file changed, explain important lines in beginner-friendly language, and give one verification checkpoint with its expected result.
- Stop after that checkpoint unless Trevor explicitly authorizes continuing. Trevor has authorized continuing with the next planned implementation step without waiting for immediate Postman reruns; that permission does not make an unrun manual check verified.
- If the request is unclear or contradicts the blueprint, explain the conflict and ask a short question before changing code.

### Current implementation checkpoint — 2026-12-15

- Trevor approved optional single JPEG/PNG photo uploads (5 MiB maximum) and a local superadmin role.
- The superadmin can list service desks, create/list authority staff, and publish or hide public announcements with photos. It must never read resident reports, history, locations, or resident evidence photos. Announcement storage is separate. No superadmin is seeded. A count-only query found one locally provisioned superadmin row on 2026-12-15; do not provision a duplicate, and do not seek or record its credentials.
- V4 adds only the `system_admin` table. On 2026-12-15, Flyway validated V1–V4 against local MySQL and reported schema version 4 up to date; Hibernate validation passed and Spring Boot started. V1–V4 are applied locally and immutable. The superadmin account has not yet been provisioned.
- Photo upload and owner/assigned-authority photo reads are implemented. Images are decoded/re-encoded, orientation is applied to pixels, and embedded metadata is discarded; V1 does not inspect EXIF GPS. Files stay outside the repository under the configured local photo directory.
- `mvn clean test` passed 56 tests and the Angular production build passed again after the latest photo-width polish. Trevor's 2026-12-14 browser screenshot confirms that an authority account displayed an uploaded photo preview in its queue and showed the metadata-removal caption. This does not prove all upload edge cases, image orientation with a camera EXIF fixture, resident retrieval, retries, superadmin UI, or live cross-authority denial.

## Preserve the V1 boundary

- V1 is a local demonstration for one Arusha pilot area with seeded demo authority accounts and in-app dashboards.
- V1 does not call real TANROADS, TANESCO, or water-provider systems and does not send email/SMS/WhatsApp notifications.
- Do not add a public map, reverse geocoder, Nominatim, national routing, chat, payments, or unrelated APIs.
- Reports route using an approved service-category/pilot-area mapping. Do not infer legal jurisdiction from a place name or pretend demo authorities are real integrations.
- Residents may type any useful landmark. Coordinates and typed place text are separate fields.

## Learning and code style

- Prefer readable Java and Angular code over clever abstractions.
- Explain new terms and why a controller, service, repository, entity, DTO, component, or service is needed.
- For Trevor's lecturer demos, teach as you build: explain the request path through controller/service/repository/database, the security decisions, and the Postman request/response. By Week 3 (14–20 Dec), aim for a thin frontend connected to available API endpoints; by Week 4 (21–27 Dec), aim for a complete backend and a simple frontend for API testing. Weeks 5–6 are for completing the frontend, teacher feedback, and stabilization.
- Build toward an early, honest end-to-end slice so Trevor can prepare a progress report and get teacher feedback before the backend is finished. In that report, separate implemented, manually verified, automated-test-only, untested, remaining work, risks, and questions. Never present planned or unverified behavior as working.
- Add short comments for non-obvious logic; do not comment every obvious line.
- Keep Spring controllers thin. Put validation, routing, status-transition, and authorization rules in appropriate backend layers.
- Use request/response DTOs; do not expose JPA entities directly.
- Follow the existing package and folder structure. Do not create another architecture or framework without approval.
- For frontend visual work, follow `frontend/UX_GUIDE.md` as the active visual source: Palette 1 and Mesa operations hierarchy. Use professional service-reporting language, readable forms, and task-focused queues. Do not add marketing copy, fictional statistics, copied template assets, unapproved animation patterns beyond the approved motion guide, or new packages without approval. Do not add the language toggle or Swahili before teacher feedback.
- The officer queue report-card layout follows Trevor's Fawn product-detail reference: evidence image beside report details/actions on wide screens, and the officer page uses up to 1840px of available width; stacked at tablet/mobile sizes without cropping evidence. The global top bar sticks and gently compacts on scroll; keep the effect brief and honor reduced-motion settings.
- Login/register: integrate the system name into the welcome area without a top bar. Use the emerald background and distinct form surface described in the guide. Show sign-out feedback as a compact dismissible notice at the bottom. Do not use `frontend/loginBG.jpeg`.

## Security is mandatory

- FR-09 is hard: residents can access only their own reports; authority staff can access only reports assigned to their authority.
- Spring method security is enabled. Put resident-only endpoints under `/api/resident/**` and authority-staff-only endpoints under `/api/authority/**`; apply explicit method checks where needed. Shared report endpoints must still enforce ownership and assigned-authority scope in backend service/repository queries.
- Enforce access in backend service/repository queries for every report, status, history, and photo request. Angular visibility checks are not authorization.
- Never trust role, resident ID, authority ID, or ownership values supplied by the browser.
- Hash passwords using Spring Security's supported password encoder. Never log passwords, tokens, precise coordinates, EXIF contents, or photo bytes.
- Use generated storage keys for images. Do not construct a filesystem path from a user filename. Do not serve the upload directory publicly.
- Do not insert actual secrets or demo passwords into tracked files. Use ignored local configuration; `.env.example` may contain placeholders only.

## Location and photo privacy

- Browser geolocation requires a user action and explicit permission. Explain that confirmed coordinates and report content are shared with the assigned authority.
- V1 does not read photo EXIF GPS; any later suggestion requires separate explicit consent and product review.
- Use only browser or manually entered coordinates for V1. The resident confirms the incident point; never silently average or overwrite disagreeing coordinates.
- Record only the confirmed coordinates, source, necessary accuracy/time, and consent details. Do not retain full EXIF metadata or log unselected location suggestions.
- Correct image orientation in its pixels and re-encode without copying source metadata. The approved image library reads orientation only.
- Validate the approved optional single JPEG/PNG image limit of 5 MiB and reject unsupported or oversized files with a clear message.
- Trevor approved `metadata-extractor` for reading image orientation on 2026-12-14. Do not use it to read GPS or other embedded location details.
- Do not send report coordinates to a third-party geocoder in V1.

## Dependencies, APIs, and database

- Do not add, update, or remove a library, Maven dependency, npm package, database table, or environment variable without explaining the need and asking the student first.
- No external API is required for V1. The app's own Spring Boot JSON REST API is the API used by Angular.
- Verify changeable framework/API behavior in official documentation when implementing it; do not invent endpoints or copy unverified package functions.
- Use Flyway migrations for schema changes. Never rely on destructive schema recreation or manual database edits as the only setup path.
- V1–V3 are already applied to Trevor's local MySQL database. Never edit these applied migrations; introduce a reviewed later migration for schema changes.
- V3 (`backend/src/main/resources/db/migration/V3__add_report_metadata.sql`) has been applied to the original database after the approved safety sequence; do not rerun it manually or edit V1/V2. V3 adds the public reference, consent metadata, pilot-area code, selected-location time, and staff history actor fields; it backfills references and uses NOT NULL, format-check, and unique constraints.
- The backup, recovery, and V3 rehearsal record is in `docs/V3_REHEARSAL_PLAN.md`. The backup restore comparisons passed. Flyway and Hibernate schema validation passed on two rehearsal schemas after an explicit mapping for `location_accuracy_m` was added to `Report.java`. Synthetic constraint checks rejected invalid references/FKs. A separate V3 run on three synthetic legacy reports generated valid unique references and preserved checked report/history values and timestamps; new metadata stayed null. The final admin replica-status check was clear; Flyway applied V3 to the original and the backend health endpoint passed.
- Trevor explicitly authorized the current V3 safety sequence on 2026-12-07: inspect and verify the backup, perform the disposable restore/rehearsal, apply V3 to the original, and start the backend only if every documented gate passes. Do not ask him to repeat approval for those steps. Stop if a mismatch, failed check, unclear target, or unexpected destructive effect appears; do not overwrite/delete the original or improvise recovery.
- For report APIs, account for Section 9 of the blueprint: routing is stored as one category on each authority, database statuses are lowercase, report coordinates are nullable, and photo columns are on `report`. Resident report create/list and owner history were previously checked. Trevor's 2026-12-14 screenshot confirms that the authority UI displayed an uploaded report photo; the same screenshot is not evidence for all photo paths or cross-authority denial.
- The resident report slice in `ResidentReportController`, its DTOs, `ReportService`, report/history mappings and repositories provides `POST /api/resident/reports` and `GET /api/resident/reports/mine`. The service derives resident identity from the authenticated principal, uses seeded category-to-authority rows, generates a public reference, records consent with server time, and saves the report plus initial history in one transaction. Treat persistence edge cases and cross-account isolation as unverified unless a specific manual checkpoint is recorded.
- Before extending the report API, review the resident slice against V1/V2/V3 and fix any concrete defects in that slice. Keep V1/V2 unchanged. Trevor authorized Angular dependency installation, frontend builds, and backend tests for the current project task. Continue those checks as needed; do not start unrelated projects or destructive database recovery.
- The resident slice uses provisional `demo-pilot`, `demo-v1` consent wording/version and the current seeded category routing. It requires a client-supplied title because V1 requires one; keep the request contract and guide aligned and flag the title rule for teacher/Trevor review. Do not present the provisional pilot or destinations as approved jurisdiction or real-agency routing.
- Current tests cover authentication/session/CSRF behavior, role gates (including superadmin/report separation), cross-role username uniqueness, report validation/routing/reference collision logic, authority status transitions/scoping, history scoping, service-category access, and photo storage validation. The latest clean suite passed 56 tests against H2 with Flyway disabled. These tests do not prove MySQL/V4 persistence, actual database rollback, real cookie attributes, camera EXIF orientation, or a live browser workflow. Keep those verification claims separate.
- The resident slice now has draft retry handling for a confirmed V3 public-reference unique collision: it rolls back the attempt and retries up to three times in a fresh transaction, while surfacing other database failures. This is unverified; in particular, do not claim MySQL constraint-name detection or rollback behavior works until Trevor approves the required checks and confirms the result.
- The authority report queue/status slice is implemented in `AuthorityReportController` and `AuthorityReportService`. It reloads staff identity to scope reads/updates to the staff member's current authority; status updates lock the scoped report and save status history transactionally. Trevor's screenshots confirm staff sign-in, queue load, a status change, and authority photo display. Broader status/history/filter/page and cross-authority checks remain open.
- The Angular frontend is in `frontend/` with resident registration/login, report submission/listing/history, optional photo upload, authority queue/status/history/photo previews, and the local admin account panel. It uses relative `/api` requests, an Angular development proxy to `localhost:8080`, and Angular's XSRF cookie/header integration. Keep Postman for API-level inspection or cases the UI cannot exercise; do not describe unshown routes as browser-verified.
- The provisional status policy is `SUBMITTED → ACKNOWLEDGED → IN_PROGRESS → RESOLVED`; `SUBMITTED` and `ACKNOWLEDGED` may instead move to `REJECTED` with a nonblank reason; `RESOLVED` and `REJECTED` are terminal. API values are uppercase; database values stay lowercase. Teacher review is still pending.
- The pilot boundary, exact category mapping, title rule, and status policy remain provisional. Use current seed rows only as clearly labelled demo data for teacher review; never describe them as approved real-world routing. Photo rule and EXIF scope are recorded as approved in `PROJECT_BLUEPRINT.md`.
- Before changing an applied versioned migration, explain the checksum and data implications. The student has authorized the current V3 backup/restore/rehearsal/application/startup sequence; do not ask them to repeat approval for those steps. Do not reset, drop, repair, or perform recovery after a failed gate without a new target-specific review and approval.
- Do not add fake password hashes or real-looking government contact details to seed data. Label demo authorities clearly and keep them disconnected from real agencies.
- Keep uploaded files outside source control. Do not store image binary data in Git or return database internals.

## Verification and handoff

- For each task, propose a small manual/API verification checkpoint and expected result. Do not run tests or destructive commands unless the student asks or approves that checkpoint.
- Include negative checks for FR-09 and input/file validation, not only happy paths.
- Do not run Git commands, stage files, commit, push, rename repositories, or change GitHub settings. The student runs Git/GitHub commands and reviews each action.
- Do not claim work is complete until the student verifies the checkpoint.
- Manual checks confirmed at different times: private staff provisioning against MySQL; resident report create/list and owner-history happy paths; a second resident receives 404 for another resident's history and an empty own-report list; a resident receives 403 from the authority queue; authority login, queue, status change, and an uploaded photo preview. On 2026-12-15, Flyway validated local MySQL at schema version 4, Hibernate validation passed, health returned OK, and a count-only query found one superadmin row. Still pending: superadmin sign-in/account-management UI, cross-authority denial, invalid-CSRF rejection while preserving the resident session, two independent resident sessions, mobile review, and fresh-setup rehearsal. Do not mark pending checks complete based on code or tests.
- Suggest updating `/docs/PROGRESS.md` only after the student confirms the checkpoint; do not mark items complete based on code generation alone.
- After the student confirms a task works, update `/docs/PROGRESS.md`: append a dated work-log entry naming the task, changed files, checkpoint/result, and any remaining issue; check off only the verified item. Do not record secrets or real resident data.
- Keep the README and project blueprint consistent when the student approves a scope or architecture change. Tell the student which documentation files you updated and why.
