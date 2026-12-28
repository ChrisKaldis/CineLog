# CineLog

CineLog is a Spring Boot and Vaadin app for recording movie viewings. PostgreSQL stores the data.

## Deploy with Docker Compose

On the Ubuntu server, install Docker Engine with the Docker Compose plugin, clone this repository, then create a server-local environment file:

```sh
cp -n .env.example .env
nano .env
```

Set `POSTGRES_PASSWORD` to a unique, strong password before starting the app. Keep `.env` private; it is ignored by Git. Do not put production credentials in `.env.example`, source code, or commit history.
Set the password before the first start: changing it in `.env` later does not change the password stored in an already-initialized database volume.
Set `TMDB_ACCESS_TOKEN` to your TMDB API Read Access Token. CineLog uses it to search for movie details and posters; do not commit the token.

Start the app and database:

```sh
docker compose up --build -d
docker compose logs -f app
```

Open `http://<server-address>:8080` (or the port set in `APP_PORT`). The database port is bound to localhost on the server and is not exposed to the network. Allow the app port through the server firewall only for clients that should access CineLog.

Stop the services with `docker compose down`. The named database volume persists. **Do not use `docker compose down -v` unless you intend to delete all CineLog data.**

## Run locally during development

Create and configure `.env` as above. To run the app from the laptop while PostgreSQL runs in Docker:

```sh
docker compose up -d postgres
set -a
. ./.env
set +a
./mvnw spring-boot:run
```

Alternatively, run both app and database in Docker with `docker compose up --build`.

## Run tests

The test suite uses the PostgreSQL database from `docker compose`; it does not start an embedded database or a Testcontainers instance.

Start the database and load the same local environment variables used by Compose:

```sh
docker compose up -d postgres
set -a
. ./.env
set +a
./mvnw test
```

The tests cover the Spring application context, media-service behavior, PostgreSQL-backed persistence, and TMDB lookup mapping. Integration tests run in transactions and roll back their database changes.

## Configuration files

- `.env` contains machine-specific database credentials and ports; never commit it or share it publicly.
- `.env.example` documents the required settings and contains placeholders only.
- `src/main/frontend/generated/`, `src/main/bundles/*.bundle`, and `target/` are build output and should not be committed.
