package io.github.prattycodes.recall;

import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class RecallApplicationTests {

    private static final String RUNTIME_PASSWORD = UUID.randomUUID().toString();
    private static final String MIGRATOR_PASSWORD = UUID.randomUUID().toString();

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7")
            .withDatabaseName("recall_test")
            .withUsername("postgres")
            .withPassword(UUID.randomUUID().toString())
            .withEnv("TEST_RUNTIME_PASSWORD", RUNTIME_PASSWORD)
            .withEnv("TEST_MIGRATOR_PASSWORD", MIGRATOR_PASSWORD)
            .withCopyFileToContainer(MountableFile.forClasspathResource("postgres/init.sql"),
                    "/docker-entrypoint-initdb.d/init.sql");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        // A pool-specific URL can otherwise override the datasource URL.
        registry.add("spring.datasource.hikari.jdbc-url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", () -> "recall_user");
        registry.add("spring.datasource.password", () -> RUNTIME_PASSWORD);
        registry.add("spring.flyway.url", postgres::getJdbcUrl);
        registry.add("spring.flyway.user", () -> "recall_migrator");
        registry.add("spring.flyway.password", () -> MIGRATOR_PASSWORD);
    }

    @Test
    void contextLoads() {
    }

    @Test
    void runtimeUsesRestrictedRole(@Autowired JdbcTemplate jdbc) {
        assertThat(jdbc.queryForObject("select current_user", String.class)).isEqualTo("recall_user");
        assertThat(jdbc.queryForObject("select has_schema_privilege('recall_app', 'USAGE')", Boolean.class))
                .isTrue();
        assertThat(jdbc.queryForObject("select has_schema_privilege('recall_app', 'CREATE')", Boolean.class))
                .isFalse();
        assertThat(jdbc.queryForObject("select has_schema_privilege('recall_history', 'USAGE')", Boolean.class))
                .isFalse();
    }

    @Test
    void flywayOwnsHistoryInDedicatedSchema(@Autowired Flyway flyway) {
        var jdbc = new JdbcTemplate(flyway.getConfiguration().getDataSource());
        assertThat(jdbc.queryForObject("select current_user", String.class)).isEqualTo("recall_migrator");
        assertThat(jdbc.queryForObject("""
                select tableowner from pg_tables
                where schemaname = 'recall_history' and tablename = 'flyway_schema_history'
                """, String.class)).isEqualTo("recall_migrator");
    }
}
