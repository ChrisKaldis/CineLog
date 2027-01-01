# CineLog

CineLog is a Spring Boot and Vaadin app for recording movie viewings. PostgreSQL stores the data.

## Deploy with Docker Compose

On the Ubuntu server, install Docker Engine with the Docker Compose plugin, clone this repository, then create a server-local environment file:

```sh
cp -n .env.example .env
nano .env
```

Set unique, strong passwords for `POSTGRES_PASSWORD`, `CINELOG_MIGRATOR_PASSWORD`, and `CINELOG_APP_PASSWORD` before starting the app. `POSTGRES_PASSWORD` is for the database administrator only; the app container receives only the migration and runtime passwords. Keep `.env` private; it is ignored by Git. Do not put production credentials in `.env.example`, source code, or commit history.
Set the passwords before the first start: changing them in `.env` later does not change credentials stored in an already-initialized database volume. For an existing installation, follow the provisioning procedure below before restarting the app.
Set `TMDB_ACCESS_TOKEN` to your TMDB API Read Access Token. CineLog uses it to search for movie details and posters; do not commit the token.

Start the app and database:

```sh
docker compose up --build -d
docker compose logs -f app
```

Open `http://<server-address>:8080` (or the port set in `APP_PORT`). The database port is bound to localhost on the server and is not exposed to the network. Allow the app port through the server firewall only for clients that should access CineLog.

### Health endpoints

CineLog exposes these health endpoints for monitoring:

- `/actuator/health` reports overall health.
- `/actuator/health/liveness` reports whether the application process is running; it does not depend on PostgreSQL or TMDB.
- `/actuator/health/readiness` reports whether the application can serve requests and includes PostgreSQL availability.

Responses expose only the aggregate status, not component details. An unhealthy endpoint returns HTTP `503`; the Docker Compose health check uses the readiness endpoint.

Stop the services with `docker compose down`. The named database volume persists. **Do not use `docker compose down -v` unless you intend to delete all CineLog data.**

### Provision an existing database

PostgreSQL runs files in `/docker-entrypoint-initdb.d` only when it initializes a new data directory. Existing volumes are not modified automatically. This procedure provisions the new roles in place and preserves the database data:

1. Keep a backup and note the current administrative username and password from `.env`. When updating `.env`, keep `POSTGRES_PASSWORD` unchanged until provisioning is complete, and add unique values for `CINELOG_MIGRATOR_PASSWORD` and `CINELOG_APP_PASSWORD`.
2. Recreate only the PostgreSQL container to load the new Compose environment and provisioning script. This keeps the named volume:

   ```sh
   docker compose up -d postgres
   ```

3. Run the script as the existing database administrator. Replace `cinelog` if the old `POSTGRES_USER` value was different. The standard PostgreSQL container allows local socket administration; if local authentication was customized, authenticate with the existing admin password.

   ```sh
   docker compose exec -T -e LEGACY_POSTGRES_USER=cinelog postgres \
     sh -c 'exec psql -U "$LEGACY_POSTGRES_USER" -d "$POSTGRES_DB" -f /docker-entrypoint-initdb.d/10-provision-roles.sql'
   ```

   The script provisions `postgres` for administration, creates or updates the two non-superuser accounts, transfers database ownership to `postgres` and existing application objects to `cinelog_migrator`, and disables login for the old bootstrap account. PostgreSQL does not allow demoting its bootstrap superuser, so that legacy account remains superuser but is no longer usable. It grants `cinelog_app` only data access, sets default privileges for future Flyway-created objects, and excludes Flyway's migration history table from runtime access.

   If authentication fails because a role password changed after provisioning, rerun this idempotent script after updating the PostgreSQL container's environment. After the first run, use `postgres` (the old bootstrap account is disabled):

   ```sh
   docker compose up -d postgres
   docker compose exec -T -e LEGACY_POSTGRES_USER=postgres postgres \
     sh -c 'exec psql -U "$LEGACY_POSTGRES_USER" -d "$POSTGRES_DB" -f /docker-entrypoint-initdb.d/10-provision-roles.sql'
   docker compose up -d app
   ```

4. Start or recreate the app after provisioning:

   ```sh
   docker compose up --build -d app
   ```

Do not remove or recreate the database volume. If provisioning fails, keep the existing app and data intact and resolve the reported database error before starting the app with the new credentials.

#### Provision from a database IDE

If you cannot run the Compose command, connect your IDE directly to the existing database as its current PostgreSQL superuser and execute `docker/postgres/provision-existing-ide.sql`. Before running it, replace the three password placeholders with the values from `.env`, replace every occurrence of `REPLACE_WITH_OLD_POSTGRES_USER` with the original `POSTGRES_USER` value (or `postgres` if already provisioned), and change `cinelog` in the `ALTER DATABASE` statement if `POSTGRES_DB` is different. Escape any single quote in a password by doubling it. Do not save or commit the edited file with real passwords. If your IDE wraps the whole script in a transaction, run the `ALTER DATABASE` statement separately with auto-commit enabled.

This IDE script performs the same in-place role, ownership, and permission updates as the Compose provisioning script. The existing superuser must have permission to create roles and alter database objects.

## Database backups

Create and restore PostgreSQL backups using the scripts and safety guidance in
[Database backups and restoration](docs/database-backup.md).

## Run locally during development

Create and configure `.env` as above. To run the app from the laptop while PostgreSQL runs in Docker:

```sh
docker compose up -d postgres
set -a
. ./.env
set +a
unset POSTGRES_PASSWORD
./mvnw spring-boot:run
```

Alternatively, run both app and database in Docker with `docker compose up --build`.

## Run tests

Docker must be running. Tests start an isolated PostgreSQL 17 Testcontainers database automatically; you do not need to start PostgreSQL through Docker Compose or configure `.env`.

```sh
./mvnw test
```

Flyway creates the test schema using a dedicated migration account, and the application connects using a separate least-privilege runtime account. Integration tests run in transactions and roll back their database changes.

## Continuous integration

GitHub Actions runs CI on pushes to `main` and pull requests targeting `main`. It verifies the Maven project, runs unit and Testcontainers integration tests using Java 21, builds the production application and Docker image, and validates the Docker Compose configuration. The tests use an isolated PostgreSQL container; CI does not need TMDB credentials, production secrets, or an external database. Docker Compose is validated without starting its services.

## Configuration files

- `.env` contains machine-specific database credentials and ports; never commit it or share it publicly. The application uses `CINELOG_APP_PASSWORD` at runtime and `CINELOG_MIGRATOR_PASSWORD` for Flyway.
- `.env.example` documents the required settings and contains placeholders only.
- `src/main/frontend/generated/`, `src/main/bundles/*.bundle`, and `target/` are build output and should not be committed.
