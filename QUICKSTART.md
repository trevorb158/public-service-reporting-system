# Local Quickstart

This project is a student prototype, not an official government service.

## Before starting

- JDK 21 and Maven are installed.
- The local MySQL server is running.
- The database and local database user are created as described in backend/README.md.

## Keep the database password local

Create the file ~/.env.local with one shell assignment:

    DB_PASSWORD="your-local-database-password"

Then restrict access to your account:

    chmod 600 ~/.env.local

Do not paste the real value into chat or commit this file.

## Start the backend

From the project root, run:

    bash backend/quickstart.sh

The script loads the local environment file without printing the password, builds the backend, and starts Spring Boot. It does not pass the password as a MySQL command-line argument. The app will report a database connection error if MySQL is unavailable or the credentials do not work. Startup automatically runs pending Flyway migrations. V1–V3 were previously confirmed on the local database; V4 adds the local superadmin table and must be applied by normal startup before using that account. Never edit an applied migration, run `flyway repair`, or reset the database as a workaround.

GET /api/health is public and returns basic status. Registration and login require CSRF tokens, and protected routes require a session. See [the backend guide](backend/README.md) for the authentication workflow and private account provisioning. See [the local demo runbook](docs/LOCAL_DEMO_RUNBOOK.md) for the resident-to-authority workflow.

The quickstart skips automated tests. It does not claim that the security or report workflows are complete.
