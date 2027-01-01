# Architecture

CineLog is a single Spring Boot process with a Vaadin UI and a PostgreSQL
database. Docker Compose runs the application and database as separate
services.

## Application components

- `web/` contains the Vaadin views, layout, dialogs, and form interactions.
- `media/` contains the movie, person, genre, and viewing model, repositories,
  and service logic. The service resolves matching movies before saving.
- `tmdb/` provides the HTTP client and maps TMDB search and details responses
  into the application's movie lookup model.
- Spring Data JPA persists application data in PostgreSQL. Flyway owns schema
  creation and updates through SQL migrations in
  `src/main/resources/db/migration/`.

The UI calls the media services; movie lookup calls TMDB when the user searches
for a title. TMDB is not required for database access or startup when running
the application locally without a token.

## Runtime services

```text
Browser -> Vaadin / Spring Boot -> PostgreSQL
                       |
                       +-----------> TMDB API
```

Compose keeps PostgreSQL data in the `cinelog-data` named volume. PostgreSQL is
published only on the host's loopback interface; the application port is
published for client access. The application has no built-in user
authentication, so restrict access at the network or reverse-proxy layer.

The database uses separate administrator, migration, and runtime roles. See
[Database roles and migrations](database.md).
