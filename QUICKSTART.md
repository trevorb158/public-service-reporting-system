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

The script loads the local environment file without printing the password, builds the backend, and starts Spring Boot. It does not pass the password as a MySQL command-line argument. The app will report a database connection error if MySQL is unavailable or the credentials do not work.

The current Spring Security default protects web requests. A plain unauthenticated request to /api/health may return 401; that means the security filter intercepted it. The temporary development login is shown in the local application startup log. Keep it local and do not share it.

The quickstart skips automated tests. It does not claim that the security or report workflows are complete.
