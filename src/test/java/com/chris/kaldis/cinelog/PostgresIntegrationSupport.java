package com.chris.kaldis.cinelog;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@Testcontainers
public abstract class PostgresIntegrationSupport {

    private static final String MIGRATOR_PASSWORD = "test-migrator-password";
    private static final String APP_PASSWORD = "test-app-password";
    @Container
    protected static final PostgreSQLContainer<?> POSTGRES = new SharedPostgreSQLContainer()
            .withDatabaseName("cinelog_test")
            .withUsername("postgres")
            .withPassword("test-postgres-password")
            .withInitScript("db/test-postgres-roles.sql");

    private static final class SharedPostgreSQLContainer extends PostgreSQLContainer<SharedPostgreSQLContainer> {
        private SharedPostgreSQLContainer() {
            super("postgres:17");
        }

        @Override
        public void stop() {
            // Keep the mapped port stable while Spring reuses the test application context.
        }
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
