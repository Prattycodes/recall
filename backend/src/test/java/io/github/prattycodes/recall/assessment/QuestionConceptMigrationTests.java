package io.github.prattycodes.recall.assessment;

import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionConceptMigrationTests {

    @Test
    void upgradingFromV2PreservesExistingQuestionsWithoutInventingConcepts() {
        String password = UUID.randomUUID().toString();
        try (var postgres = new PostgreSQLContainer("postgres:18.7")
                .withDatabaseName("recall_test")
                .withUsername("postgres")
                .withPassword(UUID.randomUUID().toString())
                .withEnv("TEST_RUNTIME_PASSWORD", UUID.randomUUID().toString())
                .withEnv("TEST_MIGRATOR_PASSWORD", password)
                .withCopyFileToContainer(MountableFile.forClasspathResource("postgres/init.sql"),
                        "/docker-entrypoint-initdb.d/init.sql")) {
            postgres.start();
            var config = Flyway.configure().dataSource(postgres.getJdbcUrl(), "recall_migrator", password)
                    .schemas("recall_history", "recall_app").defaultSchema("recall_history").createSchemas(false);
            var v2 = config.target("2").load();
            v2.migrate();
            var jdbc = new JdbcTemplate(v2.getConfiguration().getDataSource());
            UUID id = UUID.randomUUID();
            jdbc.update("""
                    with note as (
                        insert into recall_app.learning_notes (id, title, topic, content, created_at, updated_at)
                        values (uuidv7(), 'Recall', 'Learning', 'Practise retrieval.', now(), now())
                        returning id, updated_at
                    )
                    insert into recall_app.questions (id, note_id, question, difficulty, note_updated_at, created_at)
                    select ?, id, 'What should you practise?', 'EASY', updated_at, now() from note
                    """, id);
            var before = jdbc.queryForMap("select * from recall_app.questions where id = ?", id);

            assertThat(config.target("3").load().migrate().migrationsExecuted).isOne();
            assertThat(jdbc.queryForMap("select * from recall_app.questions where id = ?", id)).isEqualTo(before);
            assertThat(jdbc.queryForObject("select count(*) from recall_app.question_concepts", Integer.class)).isZero();
        }
    }
}
