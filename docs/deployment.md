# Deployment

CineLog is intended for a trusted private network. It has no built-in user
authentication; do not expose it directly to the public internet. Use firewall
rules or a reverse proxy that provides TLS and access control.

## Configure and start

Install Docker Engine with the Compose plugin, clone the repository, and create
a server-local environment file:

```sh
cp -n .env.example .env
```

Set unique values in `.env` before the first start:

| Variable | Purpose |
| --- | --- |
| `POSTGRES_DB` | Database name |
| `POSTGRES_PASSWORD` | PostgreSQL administrator password |
| `CINELOG_MIGRATOR_PASSWORD` | Flyway migration-role password |
| `CINELOG_APP_PASSWORD` | Application runtime-role password |
| `TMDB_ACCESS_TOKEN` | TMDB API Read Access Token; required by Compose |
| `APP_PORT` | Optional published application port; defaults to `8080` |
| `POSTGRES_PORT` | Optional host port for PostgreSQL; defaults to `5432` and remains bound to localhost |

Start the services and follow the application logs:

```sh
docker compose up --build -d
docker compose logs -f app
```

Open `http://<server-address>:8080`, or use the configured `APP_PORT`. Allow
access only from intended clients. The database port is bound to
`127.0.0.1` on the host and is not exposed to the network.

Changing passwords in `.env` does not update roles in an already initialized
database. For existing volumes, follow [the in-place provisioning procedure](database.md#provision-roles-in-an-existing-database).

## Health and shutdown

- `/actuator/health` reports overall health.
- `/actuator/health/liveness` reports whether the process is running.
- `/actuator/health/readiness` includes PostgreSQL availability and is used by
  the Compose health check.

Health responses expose aggregate status only. An unhealthy endpoint returns
HTTP `503`.

Stop services without deleting database data:

```sh
docker compose down
```

The named database volume persists. **Do not use `docker compose down -v`
unless you intend to delete all CineLog data.** See
[Database backup and restoration](database-backup.md) for maintenance.

`.env` is ignored by Git and excluded from the Docker build context. Do not
commit it or place production credentials in `.env.example`.
