# Public Service Reporting System

A web application for residents to submit local public-service reports with a description, landmark, confirmed coordinates, and optional photo evidence. Authority staff review reports assigned to their service desk, update their status, and provide a response note. A restricted local superadmin screen manages demo desks and staff accounts.

## Current project status

The connected Angular and Spring Boot application includes resident registration and reporting, resident report history, an authority queue with status updates, private photo upload and preview, and a limited account-administration panel. Automated verification recorded on 14 December passed 56 backend tests; the Angular production build also passed after the login background adjustment. Trevor has confirmed the authority photo preview and previously reviewed the login background. On 15 December, Flyway validated all four migrations on local MySQL and confirmed schema version 4; Spring Boot started and `/api/health` returned OK. A count-only check confirmed one superadmin row, but its login/admin workflow, broader cross-account security checks, mobile review, and a fresh local setup rehearsal still need explicit verification. See the [progress log](docs/PROGRESS.md), [teacher progress report](docs/TEACHER_PROGRESS_REPORT.md), and [project blueprint](PROJECT_BLUEPRINT.md) for detail.

## V1 scope

- Resident accounts submit service reports with a category, description, free-text landmark, and confirmed coordinates.
- A single optional JPEG or PNG photo up to 5 MiB can be attached. The backend normalizes orientation and removes embedded metadata before storing it outside the repository.
- Authority staff review only reports assigned to their service desk, including authorized photo previews, and update report status with a note.
- A local superadmin can list demo service desks and provision staff accounts. This role cannot access reports or photos.
- Reports route to in-app demo desks. Official agency connections, public maps, reverse geocoding, and notifications are outside the current implementation.

## Technology

Java 21, Spring Boot 3, Spring Security, Spring Data JPA, MySQL, Flyway, Angular, browser geolocation, and Maven.

## Run locally

Follow the [quickstart](QUICKSTART.md), then use the [local demo runbook](docs/LOCAL_DEMO_RUNBOOK.md). Keep database passwords and account credentials in ignored local configuration; never commit them. Read [Copilot instructions](.github/copilot-instructions.md) before asking Copilot to change the code.
