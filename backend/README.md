# Recall backend

Use JDK 21 and the Maven Wrapper from `backend/`. On Windows, start Docker Desktop with Linux containers. Docker must be able to run `postgres:18.7` and the Testcontainers helper images.

## Run locally

Start the existing PostgreSQL Compose service and follow the [provisioning guide](../infra/postgres/README.md) once per new database. Reuse the existing volume and roles if already provisioned.

| Environment variable | Default or required value |
| --- | --- |
| `RECALL_DB_URL` | `jdbc:postgresql://127.0.0.1:5433/recall` for both connections |
| `RECALL_DB_USERNAME` | `recall_user` |
| `RECALL_DB_PASSWORD` | Required password for the runtime role |
| `RECALL_FLYWAY_USERNAME` | `recall_migrator` |
| `RECALL_FLYWAY_PASSWORD` | Required password for the migration role |

In IntelliJ IDEA, open `backend/pom.xml` as a Maven project.

1. Under **Run → Edit Configurations**, create or select a local **Application** configuration for `io.github.prattycodes.recall.RecallApplication` with JDK 21 and the backend module.
2. Open **Environment variables** (under **Modify options** if hidden). Add the two password variables as separate rows and override the other three only if needed.
3. Under **Modify options → Add VM options**, enter `-Duser.timezone=UTC`. Leave **Store as project file** unchecked. Apply and run the configuration. Keep credentials out of shared settings and command lines.

Alternatively, with those variables supplied to your shell, run `.\mvnw.cmd spring-boot:run` in PowerShell or `./mvnw spring-boot:run` on Unix. Check `http://localhost:8080/actuator/health` after startup.

## Create a learning note

Send `POST /api/v1/notes` with `Content-Type: application/json`.

```json
{
  "title": "Productive Meditation",
  "topic": "Deep Work",
  "content": "Concentrate on a single problem while walking.",
  "source": "Deep Work by Cal Newport"
}
```

Success returns **201 Created** with `Location: /api/v1/notes/{id}`. The JSON response includes the four note fields, a server-generated UUIDv7 `id` and equal `createdAt` and `updatedAt` timestamps. Retrieving a note by URL is not implemented yet.

Title, topic and content must be nonblank and are limited to 200, 100 and 20,000 characters respectively. Source is optional and limited to 500 characters. The service strips surrounding whitespace from title, topic and source, stores a blank source as `null` and preserves content formatting.

Invalid fields return **400 Bad Request** with an `application/problem+json` body and an `errors` object keyed by field name.

## Schemas and migrations

The runtime pool uses `recall_user`. Hibernate validates mappings against `recall_app`. Flyway connects separately as `recall_migrator` and maintains `recall_history.flyway_schema_history`. Both schemas must already exist. The runtime role has no access to the history schema.

Flyway applies [V1](src/main/resources/db/migration/V1__create_learning_notes.sql) on startup to create `recall_app.learning_notes`. Put future migrations in `src/main/resources/db/migration/`. **Explicitly qualify application objects with `recall_app.`** because Flyway's default schema is `recall_history`.

## Integration tests

With Docker running, execute `.\mvnw.cmd clean verify` in PowerShell or `./mvnw clean verify` on Unix. No local Compose database or development passwords are required.

Testcontainers starts a disposable PostgreSQL 18.7 instance on a dynamically mapped port. The test fixture provisions separate logins and schemas. Tests check startup, runtime privileges, Flyway history ownership, V1 and note creation through MockMvc, including validation and committed rows. A missing Docker engine fails the test run.

Maven tests and `spring-boot:run` use UTC because the JDBC driver sends the JVM time zone at connection startup. PostgreSQL 18.7 rejected the Windows JVM alias `Asia/Calcutta` in local testing. Use the same VM option for direct IntelliJ JUnit runs or when launching the JAR.
