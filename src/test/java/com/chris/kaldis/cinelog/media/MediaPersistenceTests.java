package com.chris.kaldis.cinelog.media;

import com.chris.kaldis.cinelog.PostgresIntegrationSupport;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MediaPersistenceTests extends PostgresIntegrationSupport {

    @Autowired
    private Flyway flyway;

    @Autowired
    private MediaService mediaService;

    @Autowired
    private MediaItemRepository mediaItems;

    @Autowired
    private ViewingRepository viewings;

    @Autowired
    private PersonRepository people;

    @Autowired
    private GenreRepository genres;

    @Test
    void freshDatabaseRunsEveryMigrationAndValidatesAgainstHibernate() {
        assertEquals(7, flyway.info().applied().length);
        assertDoesNotThrow(flyway::validate);
    }

    @Test
    void logsViewingAndPersistsItThroughTheService() {
        String title = "Persistence Test " + UUID.randomUUID();
        int tmdbId = 900000000 + (int) (System.nanoTime() % 1_000_000);
        LogViewing input = new LogViewing(
                title, 2024, List.of("Test Director"), 110, Set.of("Drama"),
                LocalDate.of(2024, 6, 15), true, "Persisted viewing", tmdbId, "/test.jpg");

        Viewing viewing = mediaService.logViewing(input);

        assertNotNull(viewing.getId());
        assertNotNull(viewing.getMediaItem().getId());
        assertTrue(mediaItems.findByTmdbId(tmdbId).isPresent());
        assertTrue(viewings.existsByMediaItemId(viewing.getMediaItem().getId()));
    }

    @Test
    void wishlistAndViewingShareTheSameMovieRecord() {
        String title = "Wishlist Test " + UUID.randomUUID();
        int tmdbId = 910000000 + (int) (System.nanoTime() % 1_000_000);

        MediaItem wished = mediaService.addToWishlist(new WishlistMovie(
                title, 2024, List.of("Test Director"), 95, Set.of("Comedy"), tmdbId, "/wish.jpg"));

        Viewing viewing = mediaService.logViewing(new LogViewing(
                title, 2024, List.of("Test Director"), 95, Set.of("Comedy"),
                LocalDate.of(2024, 7, 1), false, null, tmdbId, "/wish.jpg"));

        assertEquals(wished.getId(), viewing.getMediaItem().getId());
        assertFalse(viewing.getMediaItem().isWishlisted());
    }

    @Test
    void ambiguousWishlistDoesNotCreateOrChangeDatabaseRecords() {
        String title = "Ambiguous Wishlist " + UUID.randomUUID();
        MediaItem first = manualMovie(title, 2024);
        MediaItem second = manualMovie(title, 2024);
        mediaItems.saveAllAndFlush(List.of(first, second));
        long movieCount = mediaItems.count();
        long viewingCount = viewings.count();

        assertThrows(AmbiguousMovieMatchException.class,
                () -> mediaService.addToWishlist(new WishlistMovie(
                        title, 2024, List.of(), null, Set.of(), null, null)));

        assertEquals(movieCount, mediaItems.count());
        assertEquals(viewingCount, viewings.count());
        assertFalse(mediaItems.findById(first.getId()).orElseThrow().isWishlisted());
        assertFalse(mediaItems.findById(second.getId()).orElseThrow().isWishlisted());
    }

    @Test
    void ambiguousViewingDoesNotCreateMovieOrViewingRecords() {
        String title = "Ambiguous Viewing " + UUID.randomUUID();
        MediaItem first = manualMovie(title, 2024);
        MediaItem second = manualMovie(title, 2024);
        mediaItems.saveAllAndFlush(List.of(first, second));
        long movieCount = mediaItems.count();
        long viewingCount = viewings.count();

        assertThrows(AmbiguousMovieMatchException.class,
                () -> mediaService.logViewing(new LogViewing(
                        title, 2024, List.of(), null, Set.of(),
                        LocalDate.of(2024, 8, 1), false, null, null, null)));

        assertEquals(movieCount, mediaItems.count());
        assertEquals(viewingCount, viewings.count());
        assertTrue(first.getViewings().isEmpty());
        assertTrue(second.getViewings().isEmpty());
    }

    @Test
    void personNamesAreUniqueRegardlessOfCase() {
        String name = "Case Person " + UUID.randomUUID();
        people.saveAndFlush(new Person(name));

        assertThrows(DataIntegrityViolationException.class,
                () -> people.saveAndFlush(new Person(name.toUpperCase(Locale.ROOT))));
    }

    @Test
    void genreNamesAreUniqueRegardlessOfCase() {
        String name = "Case Genre " + UUID.randomUUID();
        genres.saveAndFlush(new Genre(name));

        assertThrows(DataIntegrityViolationException.class,
                () -> genres.saveAndFlush(new Genre(name.toUpperCase(Locale.ROOT))));
    }

    @Test
    void existingRowsSurviveAnUpgradeToTheLatestMigration() throws Exception {
        String schema = newSchemaName("upgrade");
        createSchema(schema);
        Flyway atVersionSix = flywayFor(schema).target(MigrationVersion.fromVersion("6")).load();
        atVersionSix.migrate();

        long mediaItemId;
        try (Connection connection = migratorConnection();
             Statement statement = connection.createStatement()) {
            mediaItemId = insertId(statement, """
                    INSERT INTO "%s".media_item
                        (media_type, title, runtime_minutes, release_year, tmdb_id, poster_path, wishlisted)
                    VALUES ('MOVIE', 'Upgrade preserved', 105, 2022, 321, '/before.jpg', TRUE)
                    RETURNING id
                    """.formatted(schema));
            long personId = insertId(statement, """
                    INSERT INTO "%s".person (name, tmdb_person_id)
                    VALUES ('Upgrade Director', 654)
                    RETURNING id
                    """.formatted(schema));
            long genreId = insertId(statement, """
                    INSERT INTO "%s".genre (name) VALUES ('Upgrade Drama')
                    RETURNING id
                    """.formatted(schema));
            statement.executeUpdate("""
                    INSERT INTO "%s".media_item_director (media_item_id, person_id)
                    VALUES (%d, %d)
                    """.formatted(schema, mediaItemId, personId));
            statement.executeUpdate("""
                    INSERT INTO "%s".media_item_genre (media_item_id, genre_id)
                    VALUES (%d, %d)
                    """.formatted(schema, mediaItemId, genreId));
            statement.executeUpdate("""
                    INSERT INTO "%s".viewing (media_item_id, watched_on, in_cinema, comments)
                    VALUES (%d, DATE '2024-03-04', TRUE, 'Keep this viewing')
                    """.formatted(schema, mediaItemId));
        }

        flywayFor(schema).load().migrate();

        try (Connection connection = migratorConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT m.title, m.tmdb_id, m.poster_path, m.wishlisted,
                            p.name, g.name, v.comments
                     FROM "%s".media_item m
                     JOIN "%s".media_item_director md ON md.media_item_id = m.id
                     JOIN "%s".person p ON p.id = md.person_id
                     JOIN "%s".media_item_genre mg ON mg.media_item_id = m.id
                     JOIN "%s".genre g ON g.id = mg.genre_id
                     JOIN "%s".viewing v ON v.media_item_id = m.id
                     WHERE m.id = ?
                     """.formatted(schema, schema, schema, schema, schema, schema))) {
            statement.setLong(1, mediaItemId);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals("Upgrade preserved", result.getString("title"));
                assertEquals(321, result.getInt("tmdb_id"));
                assertEquals("/before.jpg", result.getString("poster_path"));
                assertTrue(result.getBoolean("wishlisted"));
                assertEquals("Upgrade Director", result.getString("name"));
                assertEquals("Upgrade Drama", result.getString(6));
                assertEquals("Keep this viewing", result.getString("comments"));
                assertFalse(result.next());
            }
        }

        try (Connection connection = migratorConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT to_regclass(?) IS NOT NULL")) {
            statement.setString(1, schema + ".idx_media_item_genre_genre");
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertTrue(result.getBoolean(1));
            }
        }
    }

    @Test
    void flywayValidationRejectsAChangedAppliedMigrationChecksum() throws Exception {
        String schema = newSchemaName("validation");
        createSchema(schema);
        Flyway isolatedFlyway = flywayFor(schema).load();
        isolatedFlyway.migrate();

        try (Connection connection = migratorConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE "%s".flyway_schema_history
                     SET checksum = checksum + 1
                     WHERE version = '7'
                     """.formatted(schema))) {
            assertEquals(1, statement.executeUpdate());
        }

        assertThrows(FlywayException.class, isolatedFlyway::validate);
    }

    private MediaItem manualMovie(String title, int releaseYear) {
        MediaItem movie = new MediaItem(title);
        movie.setReleaseYear(releaseYear);
        return movie;
    }

    private FluentConfiguration flywayFor(String schema) {
        return Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), "cinelog_migrator", "test-migrator-password")
                .locations("classpath:db/migration")
                .schemas(schema)
                .defaultSchema(schema);
    }

    private void createSchema(String schema) throws Exception {
        try (Connection connection = adminConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA \"" + schema + "\" AUTHORIZATION cinelog_migrator");
        }
    }

    private Connection migratorConnection() throws Exception {
        return DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), "cinelog_migrator", "test-migrator-password");
    }

    private Connection adminConnection() throws Exception {
        return DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private String newSchemaName(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().replace("-", "");
    }

    private long insertId(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next());
            return result.getLong(1);
        }
    }
}
