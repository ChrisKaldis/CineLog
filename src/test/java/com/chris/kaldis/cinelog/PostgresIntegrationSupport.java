package com.chris.kaldis.cinelog;

import org.testcontainers.containers.PostgreSQLContainer;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

public abstract class PostgresIntegrationSupport {

    private static final String MIGRATOR_PASSWORD = "test-migrator-password";
    private static final String APP_PASSWORD = "test-app-password";
    protected static final PostgreSQLContainer<?> POSTGRES = startPostgres();

    private static PostgreSQLContainer<?> startPostgres() {
        PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17")
                .withDatabaseName("cinelog_test")
                .withUsername("postgres")
                .withPassword("test-postgres-password")
                .withInitScript("db/test-postgres-roles.sql");
        postgres.start();
        return postgres;
    }

    @DynamicPropertySource
    static void configureDataSources(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> "cinelog_app");
        registry.add("spring.datasource.password", () -> APP_PASSWORD);
        registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registry.add("spring.flyway.user", () -> "cinelog_migrator");
        registry.add("spring.flyway.password", () -> MIGRATOR_PASSWORD);
    }
}
