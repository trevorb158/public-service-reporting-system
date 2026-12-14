# P2 Backend Skeleton: Review Notes

**Historical P2 notes:** This describes the earlier backend skeleton, not the current M3 authentication implementation. Trevor confirmed the M2 checkpoint on 2026-12-01; see [project progress](docs/PROGRESS.md) for the current status and review handoff.

## State at P2

Copilot created the backend files and reports that the build, Flyway migration, and health endpoint worked locally. Trevor still needs to verify the cleaned-up startup and migration checkpoint before M2 is marked complete.

The backend is a starter, not a finished reporting API. It currently has the Spring Boot entry point and a custom health controller. There are no JPA entity classes, application login flow, report submission endpoints, or authority dashboard endpoints.

## What the files do

- PublicServiceReportingApplication starts Spring Boot.
- HealthController defines GET /api/health.
- application.yml selects the dev profile.
- application-dev.yml configures local MySQL, Flyway, Hibernate validation, port 8080, and development logging.
- V1__initial_schema.sql creates four application tables: resident, authority, report, and report_status_history. Flyway creates flyway_schema_history automatically.
- pom.xml includes web, JPA, security, MySQL, Flyway, DevTools, and test dependencies.

## Security behavior at P2

Spring Security currently applies its default temporary development login because there is no project-specific security configuration. The generated login is not a resident or authority account. Resident password hashing and roles are not implemented yet. The health route is also protected by default.

## Database scope and limits

The starter migration contains a minimal draft schema, not every table from the project blueprint. It must be reviewed before report services or repositories are built. The demo authorities are generic placeholders for roads, water, and electricity; they do not connect to those organizations.

There are no fake resident accounts with placeholder password hashes. Resident accounts should be created by the authentication flow.

## Version and verification notes

The POM currently pins Spring Boot 3.3.4. Confirm the required course version before changing it. The quickstart uses Maven with tests skipped; a successful package build is not proof that the application workflows are secure or complete.
