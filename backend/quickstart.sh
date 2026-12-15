#!/bin/bash
# Quick start for local development. The application itself verifies DB connectivity.

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "=== Public Service Reporting System backend ==="
echo ""

if ! command -v java >/dev/null 2>&1; then
    echo "Java not found. Install JDK 21 first."
    exit 1
fi
JAVA_VERSION=$(java -version 2>&1 | head -n 1)
JAVA_MAJOR=$(java -version 2>&1 | sed -nE 's/.*version "([0-9]+).*/\1/p' | head -n 1)
if [ "$JAVA_MAJOR" != "21" ]; then
    echo "JDK 21 is required; found: $JAVA_VERSION"
    exit 1
fi
echo "Java found: $JAVA_VERSION"

if ! command -v mvn >/dev/null 2>&1; then
    echo "Maven not found. Install Maven first."
    exit 1
fi
MVN_VERSION=$(mvn -version 2>&1 | head -n 1)
echo "Maven found: $MVN_VERSION"

if [ ! -f "$HOME/.env.local" ]; then
    echo "Missing $HOME/.env.local"
    echo "Create it with a DB_PASSWORD assignment, then run chmod 600 on the file."
    exit 1
fi

# Treat the private local file as shell assignments and export them to this process.
set -a
. "$HOME/.env.local"
set +a

if [ -z "$DB_PASSWORD" ]; then
    echo "DB_PASSWORD is empty or missing in $HOME/.env.local"
    exit 1
fi

echo "Database password loaded (value hidden)."

# Rebuilding the JAR while it is running can break class loading in that process.
if command -v ss >/dev/null 2>&1 && [ -n "$(ss -H -ltn 'sport = :8080')" ]; then
    echo "Port 8080 is already in use. Stop the running backend with Ctrl+C before rebuilding."
    exit 1
fi

echo "Build output below; automated tests are not run by this quickstart."
cd "$SCRIPT_DIR"
if ! mvn clean package -DskipTests; then
    echo "Build failed. Review the Maven error above."
    exit 1
fi

echo ""
echo "Starting Spring Boot on http://localhost:8080"
echo "MySQL connection is checked by the application at startup."
echo "Press Ctrl+C to stop."
java -jar "target/public-service-reporting-0.1.0-SNAPSHOT.jar" --spring.profiles.active=dev
