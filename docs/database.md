# Database

CineLog uses PostgreSQL 17. PostgreSQL stores movie metadata, people, genres,
viewings, and wishlist state. Compose stores the database files in the
`cinelog-data` named volume.

## Database roles

| Role | Purpose | Access |
| --- | --- | --- |
| `postgres` | Database administration and provisioning | Superuser; used by the database container and maintenance scripts |
| `cinelog_migrator` | Flyway migrations and schema ownership | Can create schema objects; not a superuser |
| `cinelog_app` | Application runtime | Data access only; cannot create schema objects or read Flyway history |

The app container receives only the migrator and runtime passwords. The
administrator password is not passed to the application.

For a new data volume, PostgreSQL runs
`docker/postgres/10-provision-roles.sql` from its initialization directory.
PostgreSQL runs those initialization files only when creating an empty data
directory; changing `.env` does not update roles in an existing volume.

## Flyway migrations

Versioned SQL files live in `src/main/resources/db/migration/` and run at
application startup. Add new migrations using the
`V<number>__description.sql` naming convention; do not modify migrations
already applied to a database. Flyway validates the migration history, and
Hibernate validates the mapped schema without creating or changing tables.
Flyway's clean operation is disabled.

An existing schema without `flyway_schema_history` is not automatically
baselined. Resolve its history deliberately before starting the application;
do not enable automatic baselining to bypass migration validation.

## Provision roles in an existing database

Back up the database first. This procedure updates roles and object ownership
in place; it does not remove or recreate the database volume.

1. Record the current administrative username. Update `.env` with unique
   `CINELOG_MIGRATOR_PASSWORD` and `CINELOG_APP_PASSWORD` values. Keep
   `POSTGRES_PASSWORD` unchanged until provisioning is complete.
2. Recreate only the PostgreSQL service to load the Compose environment and
   provisioning script:

   ```sh
   docker compose up -d postgres
   ```

3. Run the script as the current database administrator. Replace `cinelog` if
   the old `POSTGRES_USER` was different:

   ```sh
   docker compose exec -T -e LEGACY_POSTGRES_USER=cinelog postgres \
     sh -c 'exec psql -U "$LEGACY_POSTGRES_USER" -d "$POSTGRES_DB" -f /docker-entrypoint-initdb.d/10-provision-roles.sql'
   ```

   The script provisions `postgres`, creates or updates the migrator and app
   roles, transfers database ownership to `postgres` and application objects
   to `cinelog_migrator`, grants runtime data access, and disables login for
   the legacy bootstrap role. PostgreSQL does not permit demoting its
   bootstrap superuser, so the legacy role remains a superuser but is disabled.

4. Start the application with the new credentials:

   ```sh
   docker compose up --build -d app
   ```

If rerunning the script after the first provisioning, authenticate locally as
`postgres`, since the old bootstrap role has been disabled:

```sh
docker compose exec -T -e LEGACY_POSTGRES_USER=postgres postgres \
  sh -c 'exec psql -U "$LEGACY_POSTGRES_USER" -d "$POSTGRES_DB" -f /docker-entrypoint-initdb.d/10-provision-roles.sql'
```

If provisioning fails, keep the existing app and volume intact and resolve the
reported error before restarting with new credentials. Never use
`docker compose down -v` during an upgrade.

### Provision with a database IDE

As an alternative, connect as the existing PostgreSQL superuser and execute
`docker/postgres/provision-existing-ide.sql`. Replace its password placeholders
with values from `.env`, replace `REPLACE_WITH_OLD_POSTGRES_USER` with the
original admin role (or `postgres` after provisioning), and change the database
name if `POSTGRES_DB` is not `cinelog`. Escape single quotes in passwords by
doubling them. Do not save or commit the edited file with real credentials. If
the IDE wraps the script in a transaction, run its `ALTER DATABASE` statement
separately with auto-commit enabled.

The IDE script requires an existing superuser with permission to create roles
and alter database objects.
