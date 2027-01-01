# Development

## Requirements

- Java 21
- Docker with the Compose plugin (for PostgreSQL and Testcontainers)
- TMDB API Read Access Token for movie lookup; optional when running locally

## Run the application locally

Create `.env` from `.env.example`, then set a local database name and unique
passwords:

```sh
cp -n .env.example .env
```

Start PostgreSQL in Docker, export the settings for the local Java process, and
run Spring Boot:

```sh
docker compose up -d postgres
set -a
. ./.env
set +a
unset POSTGRES_PASSWORD
./mvnw spring-boot:run
```

Compose requires a non-empty `TMDB_ACCESS_TOKEN` setting even when starting
only PostgreSQL; the example placeholder satisfies that requirement. For a
local app run without a real TMDB token, run `unset TMDB_ACCESS_TOKEN` after
starting Compose and before `./mvnw spring-boot:run`.

The Compose PostgreSQL service provisions the database roles when it creates a
new volume. For an existing database, see [Database](database.md).

To run both application and database in containers:

```sh
docker compose up --build
```

## Run tests

Docker must be running. The tests start an isolated PostgreSQL 17 database
using Testcontainers; they do not require Compose PostgreSQL or `.env`:

```sh
./mvnw test
```

Flyway uses a dedicated migration role, while the application uses a separate
runtime role. Persistence integration tests run transactionally.

## Build a Docker image

From the repository root:

```sh
docker build -t cinelog:local .
```

The multi-stage build compiles the Vaadin production frontend and copies only
the runnable JAR into the runtime image. Compose rebuilds the image with
`docker compose up --build`.

## CI

`.github/workflows/ci.yml` runs on pushes to `main` and pull requests targeting
`main`. It verifies the Maven project, runs unit and Testcontainers integration
tests, builds the production app and Docker image, and validates the Compose
configuration. CI uses Java 21 and does not need TMDB credentials or a
production database.

## Generated Vaadin bundles

Vaadin writes frontend bundles under `src/main/bundles/`. This repository
ignores the generated `*.bundle` files; the Maven/Vaadin build generates them
locally. The generated Vaadin `README.md` was moved here so its useful
development guidance is documented without leaving generated boilerplate in
the source tree.
