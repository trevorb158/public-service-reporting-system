# NotebookLM Source: Project and Code Map

**Prepared:** 7 December 2026
**Purpose:** Help NotebookLM teach the project structure and explain which source files to study. This is a map of the code, not a substitute for the full source code.

## How to use this source

Use this map together with the current `docs/PROGRESS.md`, `docs/TEACHER_PROGRESS_REPORT.md`, `PROJECT_BLUEPRINT.md`, `README.md`, `QUICKSTART.md`, `backend/README.md`, `frontend/README.md`, `frontend/UX_GUIDE.md`, and `docs/V3_REHEARSAL_PLAN.md`.

NotebookLM has not received every source-code file just because this map names it. Explain the architecture and the purpose of each file from this map and the uploaded documents. Do not invent exact code lines or claim to have inspected source content that was not uploaded. If Trevor wants a line-by-line explanation, ask him to add the specific file or paste a short excerpt as another source.

When sources disagree, use the latest dated progress note and this map for the current draft. Older dated work-log entries describe earlier states. Keep implemented, manually confirmed, test-only, draft, and planned work separate.

## Current project status

- The goal is a six-week student project starting 30 November 2026. Week 3 is an early connected preview and progress report; Week 4 is backend completion plus a simple frontend for trying the APIs; Weeks 5 and 6 are for the fuller frontend, teacher feedback, fixes, and submission preparation. Week 4 is not the end of the project. Trevor confirmed the actual hand-in date is 11 January 2027, superseding the earlier 24 December target.
- V1–V3 are now applied to the local MySQL database. The backup restore comparison and two isolated V3 rehearsals passed. The original backend started with Hibernate validation and `/api/health` returning OK; see `docs/PROGRESS.md` and `docs/V3_REHEARSAL_PLAN.md` for exact evidence.
- Resident registration/login and a report submission have been tried through the Angular interface. Report listing/history, staff workflow, and cross-account authorization still need live end-to-end checks; health alone does not verify report privacy.
- The initial Angular interface is connected to the backend through its local `/api` proxy. The current UI direction is documented in `frontend/UX_GUIDE.md`; Swahili/language toggle is deferred until teacher feedback.
- The authority status policy, category routing, pilot area, and consent wording are provisional and need teacher review.
- Photo upload and EXIF processing are not implemented. Photo/EXIF behavior in the blueprint is planned design, not working functionality.
- Resident- and authority-scoped report-history endpoints and expandable history views are implemented. Their live access rules still need verification with separate resident and staff sessions.
- For the teacher review, the resident interface is the primary manual path. Postman is for inspecting behavior the interface cannot show. The teacher report is a review draft and asks for feedback on the provisional scope, status flow, photo/EXIF requirements, language support, and deadline.

## Mental model: how a request moves

For a normal browser request, the intended path is:

1. A person uses a form or button in the Angular page.
2. `frontend/src/app/api.service.ts` sends an HTTP request to a relative `/api/...` URL.
3. During local development, `frontend/proxy.conf.json` forwards `/api` to the backend on port 8080.
4. Spring Security checks the session, role, and CSRF token before a protected action reaches a controller.
5. A controller in `backend/src/main/java/com/psr/controller/` reads the request and authenticated identity, then calls a service.
6. A service in `backend/src/main/java/com/psr/service/` validates rules, determines ownership/routing, and calls a repository or JDBC query.
7. A repository uses Spring Data JPA to read or write entities; some reference-data/routing queries use `JdbcTemplate`.
8. MySQL stores the data according to the Flyway schema, when the application is run after all required migration approvals.
9. A DTO converts the result to JSON. The Angular service receives it and the component updates the screen.

Teach this as the intended architecture. The resident/authority report path is still unverified end to end.

## Backend startup and configuration files

- `backend/src/main/java/com/psr/PublicServiceReportingApplication.java` — Spring Boot entry point; starts the application and contains the explicit staff-provisioning command integration.
- `backend/pom.xml` — Maven project definition: Java/Spring versions and backend dependencies, including web, security, database, Flyway, and test tools.
- `backend/src/main/resources/application.yml` — shared Spring configuration, including application and datasource/migration settings that use external configuration values.
- `backend/src/main/resources/application-dev.yml` — development-profile settings. Do not upload private values; use only a scrubbed copy if it contains local secrets.
- `backend/quickstart.sh` — local startup helper. It may build/start the backend and Flyway may apply pending migrations. V3 is applied; review any future migration before startup.

## Backend security and authentication files

- `backend/src/main/java/com/psr/security/SecurityConfig.java` — Spring Security filter-chain setup: session-based authentication, route permissions, CSRF cookie repository and token handling, logout, and development CORS rules.
- `backend/src/main/java/com/psr/security/CustomUserDetailsService.java` — loads resident or staff accounts for Spring Security authentication.
- `backend/src/main/java/com/psr/security/PasswordEncoderConfig.java` — provides the password-hashing encoder used by registration, login, and staff provisioning.
- `backend/src/main/java/com/psr/controller/AuthenticationController.java` — CSRF bootstrap, resident registration, login, and current-user endpoints; successful login creates/saves the session and changes its ID.
- `backend/src/main/java/com/psr/controller/HealthController.java` — basic health endpoint.
- `backend/src/main/java/com/psr/service/ResidentService.java` — resident account creation and lookup logic.
- `backend/src/main/java/com/psr/service/AuthorityStaffService.java` — staff account lookup/provisioning support and credential checks.
- `backend/src/main/java/com/psr/service/StaffProvisioning.java` — private development command logic for creating a staff account; not public resident registration.
- `backend/src/main/java/com/psr/entity/Resident.java` — resident account fields mapped to the `resident` table.
- `backend/src/main/java/com/psr/entity/AuthorityStaff.java` — authority staff account fields and its assigned authority ID.
- `backend/src/main/java/com/psr/repository/ResidentRepository.java` — database lookups for residents.
- `backend/src/main/java/com/psr/repository/AuthorityStaffRepository.java` — database lookups for staff.
- `backend/src/main/java/com/psr/dto/LoginRequest.java` — JSON fields accepted for login.
- `backend/src/main/java/com/psr/dto/ResidentRegistrationRequest.java` — JSON fields accepted for resident registration.
- `backend/src/main/java/com/psr/dto/AuthenticatedUserResponse.java` — safe signed-in identity data returned to the client.
- `backend/src/main/java/com/psr/dto/RegistrationResponse.java` — registration result returned to the client.
- `backend/src/main/java/com/psr/dto/ErrorResponse.java` — consistent small error response shape.

Explain that the browser's session cookie identifies a session, while the server reloads account/role data. `JSESSIONID` is intended to be HttpOnly. The CSRF cookie is deliberately readable by the Angular client so it can copy its value into the `X-XSRF-TOKEN` header; this is a different cookie and has a different purpose. Do not expose real cookie/token values in a lesson.

## Reference-category files

- `backend/src/main/java/com/psr/controller/ServiceCategoryController.java` — signed-in endpoint that returns available demo categories.
- `backend/src/main/java/com/psr/service/ServiceCategoryService.java` — obtains distinct category codes from seeded authority rows.
- `backend/src/main/java/com/psr/dto/ServiceCategoryResponse.java` — JSON shape for one category code.

The current schema stores one category on each authority rather than using a separate approved routing-rule table. This mapping is provisional demo data, not a confirmed real-world jurisdiction.

## Resident report files

- `backend/src/main/java/com/psr/controller/ResidentReportController.java` — resident-only create and “mine” list endpoints; obtains resident identity from the authenticated principal, not from a browser-supplied resident ID.
- `backend/src/main/java/com/psr/service/ReportService.java` — validates report content, coordinates, confirmation and consent; picks the single matching demo authority; generates a random public reference; writes a report and its first history row transactionally; attempts a fresh transaction after a recognized duplicate-reference collision.
- `backend/src/main/java/com/psr/entity/Report.java` — maps report values such as owner, authority, category, description, location, consent metadata, reference, status, and timestamps.
- `backend/src/main/java/com/psr/entity/ReportStatusHistory.java` — maps each status event, previous/new status, actor IDs, note, and time.
- `backend/src/main/java/com/psr/repository/ReportRepository.java` — resident-owned report page and authority-scoped queue/status lookup. Authority status updates use a pessimistic write lock and a public reference.
- `backend/src/main/java/com/psr/repository/ReportStatusHistoryRepository.java` — Spring Data repository for status-history records.
- `backend/src/main/java/com/psr/dto/CreateReportRequest.java` — incoming report fields; unknown JSON fields are rejected.
- `backend/src/main/java/com/psr/dto/ReportResponse.java` — report JSON returned to clients; converts stored lowercase status to uppercase API status and keeps a legacy null status null.
- `backend/src/main/java/com/psr/dto/ReportPageResponse.java` — page content and pagination metadata.
- `backend/src/main/java/com/psr/dto/ReportHistoryEntryResponse.java` — safe history JSON with uppercase statuses and broad actor type, without internal actor IDs.
- `backend/src/main/java/com/psr/service/ReportHistoryService.java` — checks report ownership or current staff authority before returning chronologically ordered history.

Important design ideas to explain: a public reference is an identifier, not an authorization token; the server checks ownership/authority on each read or update. The backend records server time for consent. The report and its initial history event should commit or roll back together. Collision detection and MySQL rollback behavior remain unverified.

## Authority queue and status files

- `backend/src/main/java/com/psr/controller/AuthorityReportController.java` — staff-only queue and status endpoint. It derives staff identity from the authenticated principal.
- `backend/src/main/java/com/psr/service/AuthorityReportService.java` — reloads the staff account, scopes data to its current authority, filters/paginates the queue, validates the provisional status transition, locks the report, and writes a staff-attributed history event with the status change.
- `backend/src/main/java/com/psr/dto/UpdateReportStatusRequest.java` — accepted status and optional note; unknown fields are rejected.

The provisional flow is `SUBMITTED → ACKNOWLEDGED → IN_PROGRESS → RESOLVED`; `SUBMITTED` or `ACKNOWLEDGED` may instead become `REJECTED` with a nonblank note; `RESOLVED` and `REJECTED` are terminal. API status names are uppercase while stored values are lowercase. The policy and implementation are unverified and require teacher review. These endpoints rely on V3's proposed staff actor column.

## Database migration files

- `backend/src/main/resources/db/migration/V1__initial_schema.sql` — initial resident, authority, report, and status-history tables, keys/indexes, and demo authority/category rows.
- `backend/src/main/resources/db/migration/V2__add_authority_staff.sql` — adds the staff account table and its authority relationship. It does not insert staff credentials.
- `backend/src/main/resources/db/migration/V3__add_report_metadata.sql` — applied to the local MySQL database after two isolated rehearsals. It adds public references, consent/pilot/location-capture metadata, and a staff actor column; it backfills existing references and adds format/unique/foreign-key constraints. Do not rerun it manually or edit it.

Explain that Flyway applies ordered migrations and records them. Applied V1/V2 files must not be edited. The V3 rehearsal plan exists because MySQL DDL may leave partial changes after a failure and existing data must be preserved.

## Angular frontend files

- `frontend/src/main.ts` — boots the Angular application.
- `frontend/src/app/app.config.ts` — provides Angular routing and HttpClient, including the `XSRF-TOKEN` cookie / `X-XSRF-TOKEN` header names.
- `frontend/src/app/app.routes.ts` — route table; currently empty because the initial UI is a single component view.
- `frontend/src/app/app.ts` — main component state and actions: registration/login/logout, categories, resident report submission/list, device location, authority queue, and status update.
- `frontend/src/app/app.ts` and `frontend/src/app/app.html` — also load and display expandable status history for resident and authority reports.
- `frontend/src/app/app.html` — screen markup, forms, navigation, accessibility labels, and resident/staff views.
- `frontend/src/app/app.css` and `frontend/src/styles.css` — component and global visual styling.
- `frontend/src/app/api.service.ts` — typed API client. It obtains CSRF tokens before state-changing requests and calls relative `/api/...` endpoints.
- `frontend/src/index.html` — browser document shell and page title.
- `frontend/proxy.conf.json` — forwards local `/api` calls to the backend at `http://localhost:8080` during development.
- `frontend/package.json` and `frontend/package-lock.json` — Angular and TypeScript dependencies and their lockfile; the local packages are installed.
- `frontend/angular.json`, `frontend/tsconfig.json`, and `frontend/tsconfig.app.json` — Angular workspace/build settings and TypeScript settings.
- `frontend/README.md` — how the draft UI is intended to run and its verification limits.

The GPS button uses the browser geolocation API only after a user action. A user can deny permission or enter coordinates manually. The screen asks the user to check and confirm the incident point because device location may not be the incident location. The UI currently uses provisional `demo-v1` consent text and policy version.

## Tests and what they can teach

- `backend/src/test/java/com/psr/controller/AuthenticationControllerTest.java` — authentication/session/CSRF controller behavior under Spring test requests.
- `backend/src/test/java/com/psr/controller/ServiceCategoryControllerTest.java` — reference-category route behavior.
- `backend/src/test/java/com/psr/service/ResidentServiceTest.java` — resident service behavior.
- `backend/src/test/java/com/psr/service/AuthorityStaffServiceTest.java` — staff service behavior.
- `backend/src/test/java/com/psr/service/StaffProvisioningTest.java` — staff provisioning behavior.
- `backend/src/test/java/com/psr/service/ReportServiceTest.java` — report validation, routing, references, and resident report behavior.
- `backend/src/test/java/com/psr/service/AuthorityReportServiceTest.java` — staff scoping, status transition, rejection-note, and history-write checks.
- `backend/src/test/java/com/psr/service/ReportHistoryServiceTest.java` — owner/current-authority history access and response mapping checks.
- `backend/src/test/resources/application-test.yml` — isolated test configuration.
- `backend/src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker` — test-only Mockito mock-maker setting.

The authority service has focused unit tests, and the authentication integration tests check role gates on the report/history routes. The latest recorded full run passed 49 tests using H2 with Flyway disabled. These tests do not prove Flyway V3, actual MySQL report behavior, or all live user/authority access rules. See `docs/PROGRESS.md` for the current verification record.

## Planned features to keep separate from current code

- Photo upload and secure photo storage are not implemented in the current UI/API slice.
- EXIF GPS/time extraction, image orientation correction, and metadata stripping are design requirements/proposals only. If later approved, the resident must separately opt in before photo metadata is read. Extracted photo location should be shown as a suggestion, not assumed to be the incident point; the resident chooses and confirms the incident coordinates. Remove unneeded embedded metadata before storage.
- Report history read endpoints and expandable history views are implemented but remain unverified with separate live sessions.
- Pilot jurisdiction/category routing, consent wording, and status transitions are provisional.

## Questions for NotebookLM to teach from this map

1. Explain one resident login request across Angular, CSRF, Spring Security, controller, service, database, and response.
2. Explain one resident report submission and identify what code is drafted versus verified.
3. Explain one authority status update, including why the server checks staff authority and locks a report.
4. Explain the five main database tables and how their IDs connect.
5. Explain what Postman’s method, URL, headers, JSON body, cookie jar, and response status mean, using safe fake examples.
6. Explain browser GPS permission and the difference between device location, incident location, and future photo EXIF location.
7. Ask likely mentor questions and provide short answers that honestly distinguish built, verified, drafted, and planned work.
