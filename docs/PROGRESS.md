# Project Progress

Update this file only after Trevor has run the checkpoint and confirmed the result. Copilot must not mark work complete just because it generated code.

## Current status

- **Project:** Public Service Reporting System
- **Mode:** planning/repository preparation; no application code exists yet
- **Pilot:** Arusha City Council recommended; exact boundary awaits confirmation
- **Confirmed direction:** reports route to in-app authority dashboards
- **Proposed deadline:** 11 January 2027 (six weeks from 30 November); confirm that this replaces 24 December
- **V1:** seeded demo authority accounts, no real agency/email/SMS integration

## Decisions to confirm

- [ ] Supervisor confirms Arusha City Council rather than Arusha Region.
- [ ] Supervisor/student confirms the service categories and category-to-demo-authority mapping.
- [ ] Supervisor confirms that photo evidence is optional when unavailable.
- [ ] Confirm proposed one JPEG/PNG photo, maximum 5 MiB.
- [ ] Confirm six-week deadline and revised feature-freeze date.
- [ ] Confirm demo retention/reset behavior and whether only synthetic data will be used.

## Repository preparation

- [x] Add project blueprint.
- [x] Add Copilot instructions.
- [x] Add repository README and setup instructions.
- [x] Extend `.gitignore` for generated files, secrets, local uploads, and supplied Word documents.
- [x] Rename GitHub repository to `public-service-reporting-system`.
- [ ] Confirm/initialize the local Git repository (earlier `git status` said this folder was not a repository; inspect the empty `.git` directory before initialization).
- [ ] Add HTTPS `origin`, inspect `git status`, and prepare the first commit (Trevor runs all Git commands).

## Milestones

- [ ] M0: supervisor decisions recorded and V1 boundary approved.
- [ ] M1: repository and local secrets/configuration plan ready.
- [ ] M2: Spring Boot backend runs locally; MySQL and Flyway work.
- [ ] M3: authentication and role separation work.
- [ ] M4: report submission, location confirmation, and optional photo work through the API.
- [ ] M5: authority routing, dashboard API, status transitions, and status history work.
- [ ] M6: Angular authority dashboard works against the API.
- [ ] M7: Angular resident reporting and tracking flow works.
- [ ] M8: FR-09 negative checks, mobile check, setup guide, and local demo complete.

## Work log

- 2026-11-30: Renamed the local project folder and GitHub repository to `public-service-reporting-system`; updated project documents. Local Git initialization and first push remain pending.

Add one dated entry after each verified checkpoint. Include the issue ID, what changed, the check performed, and any remaining problem. Never paste passwords, tokens, private keys, or real resident data here.
