package io.github.prattycodes.recall;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import tools.jackson.databind.json.JsonMapper;

import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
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

    @Test
    void flywayAppliedLearningNotesMigration(@Autowired Flyway flyway) {
        var jdbc = new JdbcTemplate(flyway.getConfiguration().getDataSource());
        assertThat(jdbc.queryForObject("""
                select success from recall_history.flyway_schema_history
                where version = '1' and script = 'V1__create_learning_notes.sql'
                """, Boolean.class)).isTrue();
    }

    @Nested
    class CreateLearningNote {

        private static final String ENDPOINT = "/api/v1/notes";

        private final MockMvc mvc;
        private final JsonMapper json;
        private final JdbcTemplate jdbc;

        @Autowired
        CreateLearningNote(MockMvc mvc, JsonMapper json, JdbcTemplate jdbc) {
            this.mvc = mvc;
            this.json = json;
            this.jdbc = jdbc;
        }

        @Test
        void returnsCreatedNoteAndCommitsItAsRuntimeUser() throws Exception {
            String formattedContent = "  First paragraph.\n\n\tIndented line.  \n";
            var request = Map.of(
                    "title", "  Productive Meditation  ",
                    "topic", " Deep Work ",
                    "content", formattedContent,
                    "source", " Deep Work by Cal Newport ",
                    "id", "00000000-0000-0000-0000-000000000000",
                    "createdAt", "2000-01-01T00:00:00Z",
                    "updatedAt", "2001-01-01T00:00:00Z");

            var response = mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsBytes(request)))
                    .andExpect(status().isCreated())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andReturn().getResponse();

            var note = json.readValue(response.getContentAsByteArray(), LearningNoteResponse.class);
            assertThat(note.id().version()).isEqualTo(7);
            assertThat(response.getHeader("Location")).isEqualTo(ENDPOINT + "/" + note.id());
            assertThat(note.title()).isEqualTo("Productive Meditation");
            assertThat(note.topic()).isEqualTo("Deep Work");
            assertThat(note.content()).isEqualTo(formattedContent);
            assertThat(note.source()).isEqualTo("Deep Work by Cal Newport");
            assertThat(note.createdAt()).isAfter(Instant.parse("2001-01-01T00:00:00Z"));
            assertThat(note.updatedAt()).isEqualTo(note.createdAt());

            // Read after the HTTP transaction commits, outside Hibernate's persistence context.
            assertThat(jdbc.queryForObject("select current_user", String.class)).isEqualTo("recall_user");
            var stored = jdbc.queryForObject("""
                    select id, title, topic, content, source, created_at, updated_at
                    from recall_app.learning_notes where id = ?
                    """, (rs, row) -> new LearningNoteResponse(
                    rs.getObject("id", UUID.class), rs.getString("title"), rs.getString("topic"),
                    rs.getString("content"), rs.getString("source"),
                    rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant()),
                    note.id());
            assertThat(stored).isEqualTo(note);
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void storesNullForOmittedOrBlankSource(boolean omitSource) throws Exception {
            var request = validRequest();
            if (!omitSource) {
                request.put("source", " \t ");
            }
            var response = mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsBytes(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.source").hasJsonPath())
                    .andReturn().getResponse();
            var note = json.readValue(response.getContentAsByteArray(), LearningNoteResponse.class);
            assertThat(note.source()).isNull();
            assertThat(jdbc.queryForObject("select source from recall_app.learning_notes where id = ?",
                    String.class, note.id())).isNull();
        }

        @ParameterizedTest
        @ValueSource(strings = {"title", "topic", "content"})
        void rejectsBlankRequiredFields(String field) throws Exception {
            assertInvalid(field, " \t\n ");
        }

        @ParameterizedTest
        @CsvSource({"title,201", "topic,101", "content,20001", "source,501"})
        void rejectsOversizedFields(String field, int length) throws Exception {
            assertInvalid(field, "x".repeat(length));
        }

        private void assertInvalid(String field, String value) throws Exception {
            var request = validRequest();
            request.put(field, value);
            int before = countNotes();
            mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsBytes(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors." + field).isNotEmpty())
                    .andExpect(jsonPath("$.trace").doesNotExist());
            assertThat(countNotes()).isEqualTo(before);
        }

        @Test
        void rejectsMalformedJsonWithoutEchoingTheRequest() throws Exception {
            int before = countNotes();
            var response = mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"private test input\""))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andReturn().getResponse();
            assertThat(response.getContentAsString()).doesNotContain("private test input", "Exception", "trace");
            assertThat(countNotes()).isEqualTo(before);
        }

        private Map<String, String> validRequest() {
            return new HashMap<>(Map.of("title", "Recall", "topic", "Learning", "content", "Practice retrieval."));
        }

        private int countNotes() {
            return jdbc.queryForObject("select count(*) from recall_app.learning_notes", Integer.class);
        }
    }
}
