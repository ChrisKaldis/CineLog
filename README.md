# CineLog

CineLog is a self-hosted movie-viewing log built with Spring Boot, Vaadin, and
PostgreSQL.

## Get started

- [Develop locally and run tests](docs/development.md)
- [Deploy with Docker Compose](docs/deployment.md)

## Documentation

- [Architecture](docs/architecture.md)
- [Database roles, migrations, and upgrades](docs/database.md)
- [Deployment and environment configuration](docs/deployment.md)
- [Development, tests, Docker builds, and CI](docs/development.md)
- [Database backup and restoration](docs/database-backup.md)

Back up production data before database upgrades. `.env` contains secrets and
is excluded from Git and the Docker build context; never commit it.
