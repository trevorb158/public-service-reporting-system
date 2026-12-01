# Public Service Reporting System

A student prototype web application for reporting public-service challenges with a description, a human-readable landmark, and resident-confirmed coordinates. Reports are routed to seeded authority accounts inside the application, where staff can review and update status.

This is an educational prototype, not an official government service.

## Project status

Backend starter and local database migration are present; the resident and authority workflows are not implemented yet. Read [the project blueprint](PROJECT_BLUEPRINT.md) for scope, requirements, architecture, risks, and the six-week plan. Read [Copilot instructions](.github/copilot-instructions.md) before using Copilot in this repository.

## Proposed V1

- Pilot area: Arusha City Council (awaiting confirmation).
- Categories: roads, water, and electricity (confirm the demo mapping).
- Resident report submission with free-text place description and coordinates.
- Optional photo evidence with explicit consent and privacy handling.
- Separate resident and authority staff accounts with role-based access.
- Authority-specific dashboards and status tracking inside this app.
- No real agency, email, SMS, map, or reverse-geocoding integration in V1.

## Planned stack

Java 21, Spring Boot 3, Spring Security, Spring Data JPA, MySQL, Flyway, Angular, browser geolocation, Maven, and Postman.

## Local setup

See QUICKSTART.md for local setup steps. The backend quickstart currently skips automated tests. Do not put database passwords, API keys, tokens, or private keys in this repository. See [repository setup](docs/REPOSITORY_SETUP.md) for the current local Git status and safe next-push checklist.
