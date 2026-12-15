# Public Service Reporting System

**Working project blueprint**  
**Updated:** 7 December 2026
**Pilot area:** Arusha City Council, proposed and awaiting final confirmation  
**Target:** finish within six weeks of 30 November 2026 (by 11 January 2027 at the latest)

This is the single working reference for the project. The supervisor's title and direction define the goal; details marked **Proposed** or **Open** still need confirmation. Do not treat a proposed detail as approved scope.

## 1. Project summary

Residents report problems with public services—such as road damage, water-service problems, or fallen electricity poles—by describing the issue, adding a location, and optionally attaching a photo. The system routes each report to the correct authority account inside the application. Authority staff review reports on their own dashboard and update progress. Residents can track reports they submitted.

The first release is a local, demonstrable web application for one Arusha area. It uses sample authority accounts and an agreed service-to-authority routing table. It does not connect to real TANROADS, TANESCO, water-provider, email, or SMS systems. The design should keep the report-routing rule separate from future delivery channels so those could be added later if access, approval, and time allow.

The project is sized to teach Java object-oriented programming, Spring Boot REST APIs, Spring Security, relational database design, Angular, and careful handling of photos and location data. Build a small connected backend/frontend slice early so Trevor can prepare a progress report and get teacher feedback. Use the frontend as the main demonstration path; use Postman when it helps inspect or isolate an API behavior. The authority dashboard and resident report flow are both part of the initial interface.

## 2. Problem, aim, and objectives

### Problem

Reports sent through informal channels can be difficult to route and follow up. A short description may not make the exact problem location clear. Residents and authority staff also need a simple way to see whether a report was received and what happened next.

### Aim

Build a web application that accepts public-service reports with a human-readable place description and resident-confirmed coordinates, routes reports to in-app authority dashboards, and records status updates.

### Objectives

1. Let a resident submit a categorized report with a description and exact coordinates.
2. Let the resident optionally attach a photo as supporting evidence.
3. Route reports using a preconfigured service category and pilot-area mapping.
4. Give authority staff a private dashboard for reports assigned to their authority.
5. Let authority staff update report status and add a short response.
6. Let residents view the status of their own reports.
7. Practise Java classes and object relationships, Spring controllers/services/repositories, secure API design, Angular components/services, and database migrations.

## 3. Assumptions and decisions

| Topic | Working decision | Status |
|---|---|---|
| Authority delivery | Reports appear in authority dashboards inside this app. | Confirmed by the student from the supervisor's explanation. |
| Real agency connections | No direct connection to official agency systems in V1. | Agreed V1 boundary. |
| Pilot geography | Arusha City Council, not the whole Arusha Region. | Recommended; confirm with supervisor. |
| Categories | Roads, water, and electricity. | Based on the assigned description; confirm the demo set. |
| Authority routing | Seeded demo accounts and explicit category-to-authority mapping for the pilot area. | Exact real-world mapping is open. |
| Place description | A resident can type any landmark or useful description; this is not restricted to a complete place-name list. | Recommended. |
| Coordinates | The final incident point is selected and confirmed by the resident. | Recommended. |
| Photo | Support photo evidence, but allow a report without a photo if unavailable. | Recommended; supervisor confirmation requested. |
| Geocoding | No public geocoding service in the core workflow. | Recommended for privacy and schedule. |
| Offline location data | NBS ward data may be evaluated for an optional local ward suggestion. | Later option; not required for routing V1. |
| Deadline | Six weeks from 30 Nov means a hard hand-in date of 11 Jan 2027. | Trevor confirmed this as the actual date on 14 Dec 2026; it supersedes the older 24 Dec target. |

### Routing and Arusha boundary

The report's **service category** chooses an authority from a small, seeded mapping. The typed landmark and coordinates help staff find the issue; they do not automatically determine authority jurisdiction in V1. The app will identify Arusha as the pilot area. It will not try to calculate council or road-ownership boundaries from coordinates.

Before the mapping is finalized, confirm which body should receive each demo category. Road responsibility can depend on the road type, and water service responsibility depends on the local service area. Use clearly marked demo authority accounts until the mapping is approved. Do not imply that the real agencies receive the reports.

## 4. Users and permissions

| Role | Allowed actions |
|---|---|
| Resident | Register/sign in, submit a report, see their own reports and status, and view authority responses on their own reports. |
| Authority staff | Sign in to an account tied to one authority, see only reports assigned to that authority, and update report status with a note. |
| Demo administrator | A local superadmin account can manage the demo staff accounts and view service-desk assignments. It cannot view resident report content or photos. Public deployment and agency administration remain out of scope. |

Authorization is enforced in the backend on every request. Hiding a link or button in Angular is not security. An authority ID from the browser must never be trusted to grant access; the server derives the authority from the signed-in account.

## 5. Functional requirements

The first nine requirements retain the IDs used in the proposal so they remain traceable. **FR-09 is a hard security requirement.** Later requirements extend the list.

| ID | Requirement |
|---|---|
| FR-01 | The system shall allow residents and authority staff to sign in using role-based accounts. Resident self-registration is allowed; authority staff accounts are seeded or created by an authorized setup process and cannot self-select an authority role. |
| FR-02 | The system shall allow a resident to submit a report with a service category, description, pilot area, and confirmed incident coordinates. |
| FR-03 | The system shall allow a resident to attach photo evidence to a report. A report without a photo is allowed if the supervisor approves the proposed V1 rule. |
| FR-04 | The system shall request the resident's permission before using browser geolocation and shall support manual coordinates when device location is unavailable or denied. |
| FR-05 | The system shall assign each report using the configured service-category and pilot-area routing rule. |
| FR-06 | The system shall show authority staff a dashboard of reports assigned to their authority, including the description, place text, confirmed coordinates, and available photo. |
| FR-07 | The system shall allow authorized authority staff to update a report status and add a response note. |
| FR-08 | The system shall allow a resident to view the current status and response for reports they submitted. |
| FR-09 | The system shall prevent residents from viewing other residents' private reports and prevent authority staff from viewing reports assigned to other authorities. This shall be checked on the server for every read, update, and photo request. |
| FR-10 | The system shall provide a free-text landmark or place-description field so residents can describe a location that is not in a predefined list. |
| FR-11 | The system shall capture a location-source label for the coordinates the resident confirms: photo EXIF, browser location, or manual entry. |
| FR-12 | Before reading GPS data from a photo, the system shall explain the purpose and ask for separate, explicit consent. If consent is not given, the system shall not use photo GPS to suggest a location. |
| FR-13 | When available and consented, the system shall show photo GPS and photo capture time as a suggestion, not as proof that the issue is still there. Missing EXIF GPS or timestamp shall not prevent report submission. |
| FR-14 | When available, the system shall show browser coordinates with their reported accuracy and capture time. A denied permission shall offer the manual-location path rather than silently failing. |
| FR-15 | When more than one location source is available, the system shall show the sources separately, warn when they disagree, and require the resident to confirm or manually enter the issue location. The system shall not average or silently overwrite coordinates. |
| FR-16 | The system shall validate coordinate ranges and require latitude and longitude together. It shall reject invalid values with a clear correction message. |
| FR-17 | The system shall create a unique report reference and record report creation and update times. |
| FR-18 | The system shall validate photo type and size before accepting it and shall report an understandable error if the image is unsupported, too large, or cannot be saved. Trevor approved one optional JPEG or PNG image, up to 5 MiB, on 2026-12-14. |
| FR-19 | The system shall correct photo orientation before display and remove embedded metadata from the stored image. V1 does not read photo GPS; a later GPS suggestion would require separate explicit consent and review. |
| FR-20 | The system shall expose only the current resident's reports in the resident dashboard and only the signed-in staff member's authority reports in the authority dashboard. |
| FR-21 | The system shall support the status flow `SUBMITTED → ACKNOWLEDGED → IN_PROGRESS → RESOLVED`. A report may instead move from `SUBMITTED` or `ACKNOWLEDGED` to `REJECTED` with a nonblank reason. `RESOLVED` and `REJECTED` are terminal. Invalid status changes shall be refused. This demo policy is provisional and needs teacher review. |
| FR-22 | The system shall record each status change with the report, actor, old status, new status, time, and any response note. Residents may see the history for their own reports; authority staff may see history for reports assigned to their authority. |
| FR-23 | The system shall allow authority staff to filter their dashboard by status and service category and paginate results. |
| FR-24 | The system shall require the resident to acknowledge that the submitted description, photo, and confirmed coordinates will be shared with the assigned authority. |
| FR-25 | If saving a photo fails, the system shall not leave a report that appears successfully submitted but has missing required data. It shall return a clear error and allow the resident to retry. |
| FR-26 | The system shall serve photos through an authorized application route. It shall not expose upload folders as public static files. |
| FR-27 | The system shall seed clearly marked demo service categories, pilot area, authority accounts, and routing rules so the complete workflow can be demonstrated locally. |
| FR-28 (approved local-demo extension, 2026-12-14) | A superadmin shall be provisioned privately and may view configured demo service desks and create authority-staff accounts. The superadmin shall not read report details, status history, coordinates, or photos. |

## 6. Non-functional requirements

The numeric values below are proposed acceptance targets for a local student project, not legal or production-service guarantees.

| ID | Requirement |
|---|---|
| NFR-01 Security | Passwords shall be stored only as strong one-way hashes. Roles and authority ownership shall be enforced server-side. Secrets shall be read from ignored local configuration/environment variables, never committed. |
| NFR-02 Authorization | Automated/manual verification shall prove a resident cannot fetch another resident's report/photo and an authority cannot fetch another authority's report/photo, including by changing IDs in the URL. |
| NFR-03 Privacy and consent | Browser location, EXIF reading, and sharing report details with the assigned authority shall have clear, separate user-facing explanations/consent. No hidden location collection. |
| NFR-04 Data minimization | Persist the confirmed issue coordinates, their source, necessary accuracy/time details, and consent record. Do not retain raw EXIF blocks or unselected GPS suggestions unless a reviewed requirement demonstrates a need. Do not log coordinates, photo bytes, passwords, or tokens. |
| NFR-05 Retention | V1 shall use synthetic demo accounts/reports. A retention and deletion period for real public submissions must be approved before any real deployment. Local demo photos/reports shall be removable through a documented reset process. |
| NFR-06 Upload safety | V1 photo limit is proposed as one JPEG/PNG file up to 5 MiB per report. Validate extension, declared content type, and actual file signature; use generated storage names; reject path traversal and unsupported/oversized content. |
| NFR-07 Performance | On the development laptop with 100 seeded reports, a paginated dashboard response should complete within 2 seconds under normal local conditions. Photo processing should show progress or a clear wait/error state. |
| NFR-08 Reliability | Database or file-storage failure shall produce a recoverable error. The app shall not silently lose a report or claim a photo was saved when it was not. |
| NFR-09 Maintainability | Keep a clear controller/service/repository structure, DTO validation, named status transitions, database migrations, and concise comments for non-obvious decisions. Avoid duplicated authorization logic. |
| NFR-10 Portability | Store photos behind a `PhotoStorageService`-style boundary. V1 may use a local ignored uploads directory; a later object-storage implementation should not require changing report rules. |
| NFR-11 Accessibility | Forms shall have labels, keyboard operation, readable error text, sufficient contrast, and status indicators that do not rely on color alone. |
| NFR-12 Auditability | Each status change shall identify who changed it and when. Audit entries shall not contain secrets or unnecessary personal information. |
| NFR-13 Observability | Application logs shall identify the operation/report reference and failures without logging sensitive coordinates, uploaded images, passwords, or tokens. |
| NFR-14 Testability | Routing, status transitions, upload validation, consent handling, and FR-09 authorization shall have focused verification checkpoints. Copilot must explain each proposed test/check and its expected result. |
| NFR-15 Mobile support | The resident report form shall work on a current Android mobile browser with a small screen, touch input, camera/file selection, and the browser location permission flow. The authority dashboard shall remain usable on a laptop. |
| NFR-16 Input correctness | Text and coordinate values shall be validated; UI errors shall tell the resident how to fix the input without discarding the rest of the form. |
| NFR-17 Local operation | The core application shall run locally without third-party geocoding, maps, email, SMS, or agency APIs. Internet access is not required for ordinary report creation after dependencies are installed. |

### Location and photo policy

Coordinates and names do different jobs: coordinates identify a point; a resident's landmark text explains it in familiar terms. Neither should silently replace the other.

| Source | Meaning | Capture and display | Authority and edge cases |
|---|---|---|---|
| Photo EXIF GPS | Where the camera says the image was captured. | Only inspect after a separate opt-in. If present, show it as “photo location,” with capture time when available. | It is a suggestion, not proof the problem remains there. If missing, ignore it. If stale or conflicting, warn and ask the resident to choose/adjust the incident point. |
| Browser geolocation | Where the device is when the resident asks for it. | Capture only after a clear user action and browser permission. Show source, capture time, and accuracy radius when provided. | It may be the person's current location rather than the issue. If permission is denied or data is stale, offer EXIF suggestion (if separately consented) or manual entry. |
| Manual coordinates | A location the resident enters or corrects. | Provide decimal latitude and longitude fields, clear examples, and range checks. Always provide the free-text landmark field too. | This is the last-resort source when automatic suggestions are missing or wrong; it still requires resident confirmation. |
| Confirmed incident point | The point the resident says represents the reported issue. | Show the proposed sources separately and require an explicit confirmation before submission. | This is the authoritative point for the report. Keep the selected point/source; don't silently average sources. Show a disagreement warning and let the resident select, correct, or manually enter a point. |

Additional privacy/metadata rules:

- V1 does not read photo GPS. Any future GPS suggestion requires separate explicit consent and a product/supervisor review.
- Ask separately before using browser geolocation. The browser permission dialog alone does not explain the app's sharing purpose.
- Treat GPS/EXIF as user-provided evidence, not verified truth. Coordinates can be edited or spoofed. Display their source and freshness; do not promise verification.
- Normalize orientation to the pixel data and re-encode the image without copying the source metadata. Preserve only the confirmed incident point and minimal consent/source data needed for the report. Don't retain the full EXIF block.
- Trevor approved `metadata-extractor` for reading orientation only on 2026-12-14.
- Approved upload rule: one optional JPEG/PNG image, maximum 5 MiB. Larger images and unsupported formats receive clear errors.
- Do not send incident coordinates to a public geocoder in V1. The Nominatim policy asks applications not to submit personal/confidential data and sets strict request limits. NBS publishes ward shapefiles; a local ward suggestion is a possible later improvement, not a V1 dependency.

**Scope resolution (2026-12-14):** Photo GPS/EXIF suggestions are deferred. V1 reads EXIF orientation only to rotate pixels, strips embedded metadata during re-encoding, and uses only browser or manual coordinates for the confirmed incident location.

## 7. Scope boundary

| In V1 | Out of V1 | Maybe later, only after core works |
|---|---|---|
| One Arusha pilot area, subject to supervisor confirmation | National deployment or automated national routing | Other councils/regions |
| Resident and seeded authority accounts | Real agency accounts or production system connections | Official agency API integration after approval/access |
| Road, water, and electricity categories as approved | Email/SMS/WhatsApp notifications | Notifications if an official, permitted channel is available |
| Free-text landmark plus confirmed coordinates from browser or manual entry | Public interactive maps, turn-by-turn navigation | Consent-based photo EXIF GPS suggestion and offline NBS ward-name suggestion, only after core works |
| Optional photo evidence with privacy-safe processing | Video, chat, payments, public comments | Multiple photos, if requested and time allows |
| Authority dashboards, assignment, status updates | Automatic GIS jurisdiction calculation | Council-boundary routing after a separate GIS review |
| Resident's own report/status view | Public feed of all reports | Aggregate dashboard charts after access is secure |
| Postman verification, setup guide, local demo | Cloud deployment or public operational use | Deployment only after school/supervisor approval and privacy review |

**Scope-creep rule:** if a feature needs an external account, new API/library, map, messaging, real agency integration, or more than the pilot area, stop and ask whether it is required. Prefer moving it to “Maybe later.”

## 8. Risks and open questions

| Risk or question | Why it matters | Proposed action |
|---|---|---|
| Is the pilot Arusha City Council or the entire Arusha Region? | They are different scopes and have different local authorities. | Confirm the exact boundary with the supervisor; propose Arusha City Council. |
| Which authority receives each category in the pilot area? | Road class and water service area can affect routing; incorrect mapping undermines the project. | Get the supervisor's approved demo mapping. Seed demo accounts; do not imply a real connection. |
| Is a photo mandatory? | Requiring it can block reports when a resident cannot take/upload one; optional photos need a defined workflow. | Recommend optional photo, with coordinates and description required. Confirm. |
| What does “location” mean? | Device position, photo capture point, and issue point can differ. | Use the consent and confirmation flow above; the resident confirms the issue point. |
| EXIF and orientation handling | Java support and phone formats vary; reliable processing may need an extra library. | Before choosing a library, verify official/current docs, explain the tradeoff, and ask approval. |
| Upload failure/size/network | Large phone photos can fail or fill disk. | Proposed 5 MiB one-image limit, validate before save, and show retryable errors. Confirm limit. |
| Data retention for real reports | Precise coordinates/photos can identify people or homes. | Use synthetic demo data only; ask supervisor for retention/deletion policy before real use. |
| Six-week calendar includes holidays | Available workdays may be fewer than six ordinary school weeks. | Review weekly progress; cut maybe-later work early; preserve stabilization time. |
| Old target date | Earlier plan named 24 Dec and feature freeze 22 Dec. | Superseded by the confirmed 11 Jan 2027 hand-in date; set feature freeze based on remaining work. |
| Geo datasets and package reliability | Community datasets may be stale or incomplete; coordinate matching adds GIS scope. | Keep the typed landmark/coordinate flow independent; evaluate NBS local data later. |

## 9. Data model proposal

Use a small relational model. Names and final constraints are subject to the supervisor's approval.

**Applied-schema note (updated 2026-12-15):** Flyway validated V1–V4 against local MySQL and reported schema version 4 up to date; Hibernate validation passed. V1–V4 are applied locally and must not be edited. V4 adds only the `system_admin` table and no account data. The current schema stores one `service_category` directly on each authority and photo fields on `report`, not a separate photo table. Report coordinates remain nullable in the schema although the report service requires confirmed coordinates. V3 added references, consent/location metadata, and staff history attribution. Superadmin provisioning and live account-administration checks remain pending. See `docs/PROGRESS.md` for current evidence.

| Entity | Important fields | Relationships / notes |
|---|---|---|
| `User` | `id`, `email`, `passwordHash`, `role`, `authorityId?`, `enabled`, timestamps | Resident has no authority. Authority staff belongs to exactly one authority. Never accept role/authority assignment from an untrusted public request. |
| `Authority` | `id`, `displayName`, `demoLabel`, `active` | Seed only the approved demo authorities. Label sample accounts clearly. |
| `ServiceArea` | `id`, `name`, `code`, `active` | V1 has one approved Arusha area; future areas are data, not hard-coded controller logic. |
| `ServiceCategory` | `id`, `name`, `active` | Seed the approved road/water/electricity categories. |
| `AuthorityRoutingRule` | `id`, `serviceAreaId`, `serviceCategoryId`, `authorityId`, `active` | Unique active rule per area/category in V1. Keeps routing separate and expandable. |
| `Report` | `id`, `publicReference`, `residentId`, `serviceAreaId`, `serviceCategoryId`, `authorityId`, `description`, `placeDescription`, `latitude`, `longitude`, `locationSource`, `locationAccuracyMeters?`, `status`, timestamps | Store the resident-confirmed coordinates, not a silent blend of all suggestions. Authority is assigned by backend rule. |
| `ReportPhoto` | `id`, `reportId`, `storageKey`, `mimeType`, `sizeBytes`, `createdAt` | One photo per report in V1; generated storage key, never a client path. Photo served only through authorization. |
| `ReportStatusHistory` | `id`, `reportId`, `actorId`, `oldStatus`, `newStatus`, `note`, `createdAt` | Append-only status events for audit and resident tracking. |
| `ConsentRecord` | `id`, `reportId`, `consentType`, `accepted`, `policyVersion`, `recordedAt` | Record only needed consent events; don't store unneeded device/EXIF metadata. |

## 10. REST API proposal

All application endpoints are under `/api`. Angular talks only to this API; the backend owns validation, routing, and authorization. This internal REST API is sufficient for V1; no external API is required.

| Method and path | Role | Purpose / expected result |
|---|---|---|
| `POST /api/auth/register` | Public | Register a resident only; `201 Created` or `400` validation error. |
| `POST /api/auth/login` | Public | Sign in; `200 OK` or `401 Unauthorized`. Exact session/token design is an architecture decision before implementation. |
| `POST /api/auth/logout` | Signed in | End the session/token lifecycle; `204 No Content`. |
| `GET /api/auth/me` | Signed in | Return current user role and authority summary; never return password data. |
| `GET /api/reference/service-categories` | Signed in | Return approved categories. |
| `GET /api/reference/service-areas` | Signed in | Return the one approved pilot area. |
| `POST /api/resident/reports` | Resident | Submit a report; the report is saved before its optional photo is uploaded through the photo endpoint. |
| `GET /api/resident/reports/mine?page=0&size=10` | Resident | Paginated reports owned by current resident. |
| `GET /api/reports/{id}` | Owner or assigned authority | Return report detail only if authorized; `404` when absent or outside permitted scope. |
| `GET /api/authority/reports?page=0&size=10&status=...&serviceCategory=...` | Authority staff | Implemented paginated queue scoped to the signed-in staff member's current authority, with optional status/category filters; live check pending. |
| `PATCH /api/authority/reports/{publicReference}/status` | Assigned authority staff | Implemented status transition with note and staff history attribution; `409` invalid transition, `404` outside scope; live check pending. |
| `GET /api/resident/reports/{publicReference}/history` | Resident who owns report | Implemented status-history read, scoped to the current resident; live check pending. |
| `GET /api/authority/reports/{publicReference}/history` | Staff in assigned authority | Implemented status-history read, scoped to the staff member's current authority; live check pending. |
| `POST /api/resident/reports/{publicReference}/photo` | Report owner | Upload one optional JPEG/PNG photo up to 5 MiB. The server validates and re-encodes pixels, corrects EXIF orientation, and removes embedded metadata. |
| `GET /api/resident/reports/{publicReference}/photo` | Report owner | Stream photo only after server authorization; never expose public file paths. |
| `GET /api/authority/reports/{publicReference}/photo` | Staff in assigned authority | Stream only an image attached to a report in the staff member's current authority. |
| `GET /api/admin/authorities` | Superadmin | List configured demo service desks without report or resident information. |
| `GET /api/admin/staff` | Superadmin | List authority staff account names and service-desk assignments. |
| `POST /api/admin/staff` | Superadmin | Create an authority-staff account for an existing service desk. |

Use DTOs instead of returning JPA entities. Validate on the server. Use a consistent JSON error format (proposed: Spring `ProblemDetail` / `application/problem+json`) with a safe message and field errors. Paginate dashboard lists; don't return all reports at once. API authentication and CSRF/CORS settings must be deliberately chosen before Angular integration.

For the provisional demo contract, report status values in API requests and responses are uppercase as in FR-21; database values remain lowercase. Resident and authority response DTOs convert non-null statuses to uppercase and preserve legacy nulls. The authority slice uses the applied V3 fields. The resident create path has had a manual UI smoke check; list/history and staff flows still need end-to-end verification. Status rules remain subject to teacher review.

## 11. Architecture and repository layout

Use a **single-repository monolith**: one backend service and one Angular app. This is easier to build, explain, and run locally than microservices.

```text
project-root/
├── backend/                 # Java 21, Spring Boot 3, Maven
├── frontend/                # Angular
├── docs/
│   ├── PROGRESS.md
│   └── REPOSITORY_SETUP.md
├── .github/
│   └── copilot-instructions.md
├── PROJECT_BLUEPRINT.md
├── README.md
└── .gitignore
```

Backend layers:

- **Controller:** receives HTTP requests, checks request shape, returns HTTP responses.
- **Service:** applies report-routing, state-transition, consent, and authorization rules.
- **Repository:** reads/writes database records.
- **Entity:** represents persisted domain records.
- **DTO:** safe request/response shapes for the API.
- **Photo storage boundary:** handles generated file keys and local storage; keeps file operations out of controllers.

Frontend areas:

- Resident report form and location-confirmation step.
- Resident “My Reports” and status/history view.
- Authority dashboard, filters, report detail, photo/coordinate display, and status update.
- Angular services call the backend; components focus on screen behavior.

Development order: complete live resident report/list checks and staff setup → verify the report APIs and FR-09 access separation → use the connected frontend as the primary manual demo path → use Postman for API-level inspection or cases the UI cannot exercise → finish the dashboards and demo guide. V1–V4 are applied locally; review any future migration before startup.

## 12. Technology stack

| Technology | Role in V1 |
|---|---|
| Java 21 | Backend language and object-oriented model. |
| Spring Boot 3, Spring Web | Backend REST API. |
| Spring Security | Authentication and role/authority authorization. |
| Spring Data JPA | Database access and relationships. |
| MySQL | Local relational database. Create a new database for this project; do not reuse the old `social_scheduler` schema. |
| Flyway | Versioned schema and demo seed data. Never put real secrets in migrations. |
| Angular | Resident and authority web interface. |
| Browser Geolocation API | Optional device-location suggestion after user action/permission. |
| metadata-extractor + Java ImageIO | Read EXIF orientation, rotate pixels, then re-encode without retaining source metadata. Do not read photo GPS. |
| Maven, Postman, Git/GitHub | Build/dependency management, API checks, and version history. Git commands and commits are run by Trevor. |
| Spring `RestClient` | Not needed in V1. Consider only if a later, approved official external integration is added. |

No map SDK, reverse-geocoding service, or email/SMS provider is approved for V1. The student approved metadata-extractor for EXIF orientation on 2026-12-14; the implementation does not read photo GPS. Explain and ask before adding unrelated dependencies.

## 13. Six-week plan and checkpoints

The plan assumes work starts Monday 30 November 2026. Six calendar weeks ends Monday 11 January 2027, the confirmed hand-in date Trevor provided on 14 December. This supersedes the earlier 24 December target. The holiday period reduces available workdays, so progress must be reviewed weekly and optional features cut early.

| Week | Dates | Goal and user checkpoint |
|---|---|---|
| 1 | 30 Nov–6 Dec | Confirm pilot area, authority mapping, photo rule, and schedule; rename GitHub repo; prepare local repo; create backend skeleton, DB schema, Flyway, and safe local configuration. **Checkpoint:** explain the folder/layer structure and connect to the local database. |
| 2 | 7–13 Dec | Implement resident/authority identities, seeded demo accounts, login, server-side role checks, reference data, and basic report API. **Checkpoint:** use Postman to show resident versus authority access. |
| 3 | 14–20 Dec | Build the smallest useful end-to-end backend/frontend slice from available APIs and prepare a progress report. **Checkpoint:** show the teacher the connected slice, explain what works, and list what remains or needs a decision. |
| 4 | 21–27 Dec | Apply teacher feedback and finish the backend contract: authentication/staff login, reference data, report submission/reads, location validation, routing, status/history, and server-side FR-09. Use a simple frontend plus Postman to exercise the APIs; prepare a backend walkthrough. **Checkpoint:** demonstrate the working resident-to-authority flow and cross-user/cross-authority denial. |
| 5 | 28 Dec–3 Jan | Build out the Angular authority dashboard and resident submission/tracking screens; incorporate teacher feedback where feasible. **Checkpoint:** run the complete workflow locally; feature freeze planned at end of week 5. |
| 6 | 4–10 Jan (final hand-in target 11 Jan) | Fix important issues, run agreed verification, prepare setup guide, seed demo data, and rehearse. **Checkpoint:** fresh local setup and a clear demo from login to resolved report. |

If week 2 or week 3 slips, show the teacher the smallest honest working slice and list the remaining work; postpone EXIF extraction or ward auto-suggestion before postponing FR-09, report routing, the authority dashboard, or resident status view. Never trade authorization correctness for schedule. Trevor's current Week 3/4 demo checkpoints and requirement to explain the backend are also recorded in `docs/PROGRESS.md`. The confirmed hand-in date is 11 January 2027.

## 14. GitHub issues / task breakdown

Create one GitHub issue per task. Complete one issue, review the diff, learn the concept, and verify before starting the next.

| Issue ID | Task | Verification checkpoint |
|---|---|---|
| P0 | Confirm scope decisions and repo rename | Supervisor answers captured in `docs/PROGRESS.md`; no code changes. |
| P1 | Prepare repository docs, ignore rules, and local configuration plan | `git status` shows only intended docs; secrets/SRS excluded. |
| P2 | Create Spring Boot backend skeleton and run locally | App starts; health check/first endpoint responds. |
| P3 | Configure MySQL and Flyway | Fresh schema migrates; database credentials stay local. |
| P4 | Define entities, DTOs, validation, and seed reference data | Explain relationships; Postman reads category/area reference data. |
| P5 | Add authentication and roles | Resident and authority demo accounts sign in; role assignment cannot be forged. |
| P6 | Add report submission and private report reads | Postman creates report; resident sees only own report. |
| P7 | Add consent-aware location handling | Browser/manual/EXIF source labels, user confirmation, mismatch behavior verified. |
| P8 | Add safe local photo storage and authorized photo reads | Bad file rejected; good photo displays; raw uploads are ignored by Git; cross-role access denied. |
| P9 | Add authority routing, queue, filters, and status history | Report appears in correct demo queue; invalid status changes rejected. |
| P10 | Build authority Angular dashboard | Staff sees assigned queue/detail and updates a permitted status. |
| P11 | Build resident Angular reporting and tracking | Resident submits and follows own report on mobile-sized screen. |
| P12 | End-to-end local demo, README/setup guide, and hand-in | Fresh setup guide works; demo can be completed without external agency APIs. |

For every issue, ask Copilot for a small change only. Before accepting its diff, inspect changed files, explain the code back in your own words, run the checkpoint you approve, and paste errors or diff excerpts to the mentor for review.

## 15. Repository and publication plan

GitHub repository: public-service-reporting-system. The local folder is ~/Projects/public-service-reporting-system. This is a student prototype, not an official government service.

The initial documentation commit has been pushed. The backend starter and cleanup edits are local and remain uncommitted until Trevor reviews and verifies them. Before any future push, inspect the staged file list and ensure it contains no passwords, local config, uploads, database dumps, SRS attachments, or personal report data.

Trevor runs all Git commands. Never put tokens, passwords, private keys, or one-time codes in chat or Copilot prompts.

## 16. Definition of done

V1 is complete when:

- A resident can sign in and submit a report with service type, free-text landmark, and confirmed coordinates; a photo can be attached if available.
- The report is routed to a seeded authority account for the approved Arusha pilot mapping.
- That authority account can view only its queue and update valid statuses with a note.
- The resident can view only their own reports and see status/history.
- Browser, EXIF, and manual location options follow consent and confirmation rules; invalid or conflicting data is handled clearly.
- Photos are type/size checked, orientation-corrected, metadata-stripped as approved, stored outside Git, and served only after authorization.
- FR-09 has explicit cross-user/cross-authority verification.
- A clean local setup and demo guide work by the agreed deadline.
- No V1 dependency on Nominatim, external maps, real agencies, or paid services exists.

## 17. Learning workflow

For each task, the mentor should teach one small step at a time: what/why, exact action, expected result, and one short learning point. Do not dump a whole project implementation at once. Copilot may draft code, but Trevor reads and owns the result. The mentor reviews the pasted code/diff, explains bugs and security issues, and gives the next step. Trevor runs Git commands and commits only after the milestone works.

When using unfamiliar or changeable API/library behavior, check the official documentation at the time of implementation. The NBS GIS files are reference data, not a live reverse-geocoding API. The community geodata package/API options in the research notes are not required for V1 and should be re-evaluated before use.

## Sources and reference notes

- [NBS Tanzania GIS / shapefile downloads](https://www.nbs.go.tz/index.php/statistics/topic/gis) — official ward-level boundary data; check the current file and terms before use.
- [NBS Arusha City Council ward report](https://www.nbs.go.tz/uploads/statistics/documents/en-1705484561-Administrative_units_Population_Distribution_Report_Tanzania_Mainland_volume1b.pdf) — official ward names for Arusha City Council.
- [OpenStreetMap Nominatim usage policy](https://operations.osmfoundation.org/policies/nominatim/) — not selected for V1 because coordinates are sensitive and the service has strict usage rules.
- [tz-geo-data package README](https://github.com/matayo-ayo/tz-geo-data) and [Tanzania GeoData API README](https://github.com/EmmanuelMmanda/Tanzania-GeoLocation-API-for-regions--districts-and-wards) — community options; their documented functions provide administrative lists/postcode lookup, not a verified coordinate-to-ward service.
