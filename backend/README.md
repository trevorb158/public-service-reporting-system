# Backend: Public Service Reporting System

Java 21 and Spring Boot REST API skeleton for the local student prototype.

## What exists now

- Spring Boot entry point and a custom GET /api/health controller.
- MySQL connection configuration and the V1 Flyway migration.
- No JPA entity classes, resident registration, authority login, report APIs, or Angular app yet.
- Spring Security currently uses Spring Boot's temporary default development account. App roles and password hashing for resident accounts have not been implemented.
- Actuator is not a dependency; the health route is a custom controller.

## Dependencies

- Spring Web: HTTP endpoints and embedded server.
- Spring Data JPA: database mapping and repositories, to be used when entities are added.
- Spring Security: request security infrastructure; no project-specific authentication flow yet.
- MySQL Connector/J: JDBC driver for MySQL.
- Flyway core and Flyway MySQL support: versioned schema migrations.
- Spring Boot DevTools: development restart support.
- Spring Boot test and Spring Security test: test libraries; the current quickstart skips running tests.

## Local startup

1. Ensure MySQL is running and the database plus psr_user have been created locally.
2. Store DB_PASSWORD in ~/.env.local and restrict the file with chmod 600.
3. From the repository root, run:

       bash backend/quickstart.sh

The script loads the password into its environment and starts the application. It does not print the password or pass it to the mysql client command line. Do not paste the password into chat or put it in Git.

The tracked development configuration requires DB_PASSWORD; it has no example-password fallback. If the application fails to connect, check that MySQL is running and that the local database user and password match.

## Security and health check

Spring Boot's default security currently protects the health route. The username is user and the temporary password is printed in the local startup log. Use these only on your own machine; never share the password. A plain unauthenticated request may return 401 until we deliberately configure health-route access.

The current Spring Security default is temporary. The next authentication milestone will design resident accounts, seeded authority staff, password hashing, and role-based server authorization.

## Database migrations

V1 creates the first local schema and demo authority reference rows. Flyway records successful migrations in its own schema-history table. Do not edit an applied V1 migration or reset a database unless the student has approved the reset. Future schema changes normally belong in a new V2 migration.

The migration is an initial draft, not the complete project schema. Confirm categories and routing rules before building report entities around it.
