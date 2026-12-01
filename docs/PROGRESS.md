# Project Progress

Only mark a checkpoint complete after Trevor has run it and confirmed the result. Copilot's report alone is not confirmation.

## Current status

- Project: Public Service Reporting System
- Repository setup: complete and pushed.
- Backend: starter runs locally; Trevor confirmed the MySQL connection, clean V1 schema, and demo seed rows.
- M2 verification: complete. Automated tests were skipped; application login and report workflows are still future work.
- Pilot: Arusha City Council is recommended; exact boundary remains open.
- Confirmed direction: reports go to in-app authority dashboards; there is no live agency integration.
- Proposed target: 11 January 2027, six weeks after 30 November; confirm whether this replaces 24 December.
- V1 should use demo data only.

## Decisions to confirm

- [ ] Confirm pilot boundary and service-to-demo-authority mapping.
- [ ] Confirm roads, water, and electricity as the V1 demo categories.
- [ ] Confirm whether a report may be submitted without a photo.
- [ ] Confirm proposed photo rule: one JPEG/PNG, up to 5 MiB.
- [ ] Confirm the 11 January 2027 target and revised feature-freeze date.
- [ ] Confirm demo data retention/reset expectations.
- [ ] Confirm the course requirement for Spring Boot 3.3.4 before changing the pinned version.

## Repository preparation

- [x] Add project blueprint, README, Copilot instructions, and ignore rules.
- [x] Rename the local folder and GitHub repository to public-service-reporting-system.
- [x] Initialize local Git on main, add origin, configure project-specific identity, commit, and push the initial documentation.

## Milestones

- [ ] M0: supervisor decisions recorded and V1 boundary approved.
- [x] M1: repository and local secrets/configuration plan ready.
- [x] M2: backend starts locally; MySQL connection and Flyway V1 schema are confirmed by Trevor.
- [ ] M3: authentication and server-side role separation work.
- [ ] M4: report submission, location confirmation, and optional photo work through the API.
- [ ] M5: authority routing, queue, status transitions, and history work.
- [ ] M6: Angular authority dashboard works.
- [ ] M7: Angular resident submission and tracking work.
- [ ] M8: access-control checks, mobile check, setup guide, and local demo complete.

## Work log

- 2026-11-30: Renamed the local folder and GitHub repository to public-service-reporting-system; initialized Git, configured project-specific identity, committed the project documents, and pushed main.
- 2026-12-01: **M2 verified by Trevor** after cleanup. The local demo database was reset, the quickstart built the backend with automated tests skipped, Spring Boot connected to MySQL 8.4, Flyway validated schema version 1, and Trevor confirmed the expected clean demo schema and seed rows. Authentication and report workflows remain unimplemented. Local code/documentation changes are not yet committed or pushed.
- 2026-12-01: Copilot reported creating the backend starter, V1 migration, and local startup files. Copilot reported a successful build, migration, and health request. These results are pending Trevor's re-check after cleanup. Files reviewed: backend/pom.xml, backend/quickstart.sh, backend/src/main/resources/application-dev.yml, backend/src/main/resources/db/migration/V1__initial_schema.sql, backend README, QUICKSTART.md, and P2_SKELETON_SUMMARY.md.
