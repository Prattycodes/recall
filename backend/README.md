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

## Learning notes API

| Method and path | Success | Behaviour |
| --- | --- | --- |
| `POST /api/v1/notes` | 201 Created | Returns the full note and a `Location` header pointing to `/api/v1/notes/{id}`. |
| `GET /api/v1/notes/{id}` | 200 OK | Returns one full note by UUID. |
| `GET /api/v1/notes` | 200 OK | Returns a page of summaries, optionally filtered by topic. |
| `PUT /api/v1/notes/{id}` | 200 OK | Replaces all editable fields and returns the full note. |
| `DELETE /api/v1/notes/{id}` | 204 No Content | Permanently deletes the note and its generated questions. Returns an empty body. |

### Create and replace

Use `Content-Type: application/json` for POST and PUT. Both accept the same request body.

```json
{
  "title": "Productive Meditation",
  "topic": "Deep Work",
  "content": "Concentrate on a single problem while walking.",
  "source": "Deep Work by Cal Newport"
}
```

Example full note returned by POST, individual GET or PUT

```json
{
  "id": "019b5654-7820-7abc-8def-123456789abc",
  "title": "Productive Meditation",
  "topic": "Deep Work",
  "content": "Concentrate on a single problem while walking.",
  "source": "Deep Work by Cal Newport",
  "createdAt": "2026-01-10T10:00:00Z",
  "updatedAt": "2026-01-10T10:00:00Z"
}
```

Title, topic and content must be nonblank and are limited to 200, 100 and 20,000 characters respectively. Source is optional and limited to 500 characters. The service strips surrounding whitespace from title, topic and source, stores a blank source as `null` and preserves content formatting.

The server generates the UUIDv7 and timestamps. PUT preserves the ID and creation time. Omitting `source`, sending `null` or sending a blank value clears it. The update time changes only when the normalized values change.

### List and filter

For example, `GET /api/v1/notes?topic=Deep%20Work&page=0&size=20` returns the first page of notes about Deep Work.

| Parameter | Default | Rules |
| --- | --- | --- |
| `page` | 0 | Zero-based, non-negative integer. The offset `page × size` must fit a signed 32-bit integer. |
| `size` | 20 | Integer from 1 to 100 inclusive. |
| `topic` | All topics | Surrounding whitespace is removed. Blank values disable filtering. Matching is exact and case-insensitive. |

Results are ordered by `updatedAt` descending, then by `id` descending. Pages with no matching rows return 200 and an empty `items` array. Totals describe the entire filtered result.

```json
{
  "items": [
    {
      "id": "019b5654-7820-7abc-8def-123456789abc",
      "title": "Productive Meditation",
      "topic": "Deep Work",
      "updatedAt": "2026-01-10T10:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "hasNext": false
}
```

### Errors

Invalid fields, malformed JSON, invalid UUIDs and invalid pagination return **400 Bad Request**. Individual GET, PUT and DELETE return **404 Not Found** for a missing note. Errors use `application/problem+json`. Field validation also includes an `errors` object.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid note fields.",
  "instance": "/api/v1/notes",
  "errors": { "title": "must not be blank" }
}
```

## Generate a recall question

AI is off by default. Notes CRUD needs no provider credentials. The server binds to `127.0.0.1:8080` because this demonstration has no authentication. Keep it local and do not publish or proxy the endpoint.

### Enable locally

After review, open the same private IntelliJ run configuration described above and add the following environment variables. Restart Recall to apply changes.

| Variable | Purpose |
| --- | --- |
| `RECALL_AI_ENABLED` | Set to `true` to enable OpenAI chat. Omit or set to `false` to disable it. |
| `OPENAI_API_KEY` | Supply your key privately through the backend environment. Never put it in source, shared run settings or a request. |
| `RECALL_AI_MODEL` | Optional, defaults to `gpt-5.4-nano`. Overrides must support Chat Completions and strict JSON Schema output. |
| `RECALL_AI_EVALUATION_MAX_COMPLETION_TOKENS` | Optional positive integer for answer evaluation only. Defaults to `1000`. |

Startup makes no generation request. Each manual generation sends the selected note's title, topic and content to OpenAI and can incur charges. Use only material you are comfortable sending. Question generation has a 300-token completion limit and a 30-second timeout with no provider retries. A timeout can still incur charges.

### API

Send `POST /api/v1/notes/{noteId}/questions` with a saved note UUID and no body. Each successful request stores a new question and its private grading rubric, then returns **201 Created**. Example response

```json
{
  "questionId": "019ba52e-28e0-7338-b842-824941df11af",
  "noteId": "019b5654-7820-7abc-8def-123456789abc",
  "question": "What should you focus on during a productive meditation walk?",
  "difficulty": "MEDIUM",
  "createdAt": "2026-01-10T10:01:00Z"
}
```

The assessment service reads the note through `LearningNoteService.get`. Its read-only transaction finishes before generation. Content must contain at least 20 non-whitespace characters and fit within 8,000 characters including whitespace. Longer notes remain intact and the storage limit stays at 20,000. No note is truncated.

Spring AI's `ChatClient` sends system instructions and a separate literal JSON message containing only the three note fields. The prompt treats all three as untrusted data. One strict structured request generates a nonblank question (up to 500 Unicode code points, with no embedded null characters), difficulty (`EASY`, `MEDIUM` or `HARD`) and `expectedConcepts`. The prompt asks for only the distinct points required to answer the question from the note content. A single point is enough for a simple question. Expected concepts stay out of the creation response.

**Minimum sufficient answer.** The generator identifies the shortest conceptually complete answer supported by the note. It checks each proposed criterion by asking, “Could a learner completely and correctly answer this question without mentioning this concept?” If so, it excludes that criterion. A detail can be relevant to the topic and still be unnecessary for the question. The minimum answer and reasoning stay private.

For example, “Where should an external AI call run relative to a database transaction?” can be answered completely with “Outside the transaction.” Connection pool exhaustion explains why that placement matters. Requiring that explanation or a design for short transactions would grade extra knowledge the question never requested.

This guidance applies to newly generated questions. Existing questions retain their stored rubrics. The loopback tests verify the instructions sent to the provider. They cannot establish whether a live model consistently selects indispensable criteria.

A rubric contains 1–5 nonblank concepts of at most 160 Unicode code points each. Recall rejects duplicates after Unicode NFC normalization, lowercasing with the root locale, trimming and collapsing whitespace. The comparison key stays internal. The original wording is stored in the order generated.

The 300-token generation budget is unchanged. One question and a few short concepts should fit typical requests, but five long concepts or token-intensive text may exceed that budget. The character limits are validation ceilings. A truncated or malformed result can cause HTTP 502. Check actual usage and truncation rates before increasing cost limits.

After validation, `QuestionWriter` starts a short transaction and asks Notes to read the note again under a shared row lock. If the note disappeared or its snapshot changed, Recall discards the result. The lock prevents edits and deletion between this check and commit. The writer inserts the question and all its concepts in that transaction. A failed concept insert rolls back the question and all earlier inserts. HTTP 201 follows commit. Provider failures and invalid responses never reach the writer.

Recall generates the question UUIDv7 and UTC creation time. Each row records the note ID and the original `updatedAt` in `note_updated_at`. Later edits preserve existing questions and their version timestamps. Deleting the note removes its questions and their rubrics. Repeating a request can incur another charge and create another row, even if the text is identical.

| Problem status | Meaning |
| --- | --- |
| 400 | Invalid note UUID |
| 404 | Note missing before generation or deleted before saving |
| 409 | Note changed during generation. Review the updated note before requesting another question. |
| 422 | Insufficient or excessive note content |
| 502 | Invalid model output or provider failure |
| 503 | Generation disabled, key missing, rate limited or temporarily unavailable |
| 504 | Provider timeout |

## Evaluate an answer

Use the `questionId` from a successful question generation response. Send `POST /api/v1/questions/{questionId}/evaluations` with `Content-Type: application/json`.

```json
{
  "answer": "I would concentrate on a single problem."
}
```

The answer must be a nonblank string of at most 4,000 Unicode code points, including surrounding whitespace. Recall trims the edges and preserves internal spacing and line breaks. Instruction-like text is treated as answer data.

Example **200 OK** response

```json
{
  "questionId": "019ba52e-28e0-7338-b842-824941df11af",
  "verdict": "CORRECT",
  "correctConcepts": ["Focus on one problem"],
  "missingConcepts": [],
  "misconceptions": [],
  "feedback": "You identified the single focus of the exercise.",
  "idealAnswer": "Concentrate on one problem as you walk."
}
```

### How Recall grades the answer

Each attempt uses the same persisted rubric. The backend assigns temporary provider labels `RUBRIC_ITEM_1` through `RUBRIC_ITEM_5` from stored positions. The evaluator receives the expected concepts, question, note content and answer. It reports `assessable`, exactly one `COVERED` or `MISSING` result per label, misconceptions, feedback and an ideal answer. It cannot supply the verdict. Recall rejects missing, duplicate, unknown or extra labels and contradictory results with HTTP 502.

Java builds `correctConcepts` and `missingConcepts` from the stored text in position order, regardless of the order of AI results. The public response uses the saved question ID and omits internal labels and coverage records. Java applies these rules in order.

| Verdict | Rule |
| --- | --- |
| `INSUFFICIENT_ANSWER` | The answer is unassessable. All concepts must be missing and misconceptions empty. |
| `CORRECT` | Every concept is covered and there are no misconceptions. |
| `PARTIALLY_CORRECT` | At least one concept is covered and there is a gap or misconception, including full coverage with a misconception. |
| `INCORRECT` | An assessable attempt covers zero concepts. |

The provider should accept paraphrases, ignore minor language errors and distinguish a contradiction from an omission. Misconceptions are limited to five entries of 160 Unicode code points each. Feedback and the ideal answer must be nonblank and are limited to 600 and 1,000 code points respectively. If the provider echoes an active label as a standalone word in these fields, Recall returns 502. References to spreadsheet cell `C1` or proficiency levels `C1` and `C2` are valid learning content.

A fixed rubric prevents new grading requirements from appearing in the concept lists on each attempt. The model may still generate a poor rubric, miss equivalent wording, misjudge assessability or give unsupported feedback. Identical validated coverage and misconception inputs produce the same verdict. Repeated model assessments may differ.

### Legacy questions

V3 preserves questions created without a rubric. Evaluation returns **409 Conflict** before contacting the provider for any question with no concepts. Generate a fresh question from the current note and submit the answer using its new ID.

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "code": "QUESTION_RUBRIC_UNAVAILABLE",
  "detail": "This question has no grading rubric. Generate a fresh question to evaluate an answer."
}
```

### Freshness and privacy

Recall reads the question, note and ordered rubric in a short read-only `REPEATABLE_READ` transaction. No database transaction or row lock spans the AI request. If the note's update timestamp differs from the timestamp captured when the question was generated, request a new question. This applies even to edits of metadata. An already stale question is rejected before contacting the provider. After the call, Recall rechecks the full snapshot in a second transaction and discards feedback if any record disappeared or changed.

**Recall does not persist answer attempts or evaluations.** Evaluation uses the [same AI configuration](#enable-locally) as question generation. It is disabled by default. Enable it with `RECALL_AI_ENABLED=true` and a private backend `OPENAI_API_KEY`. The optional `RECALL_AI_MODEL` override applies to both features.

Each evaluation sends the note content, saved question text, labelled concepts and trimmed answer to OpenAI. Recall keeps database IDs and credentials out of the prompt. Submit only material you are comfortable sharing with the provider. Requests can incur charges even if the result is discarded or times out.

Evaluation defaults to 1,000 completion tokens. Set `RECALL_AI_EVALUATION_MAX_COMPLETION_TOKENS` to override `recall.ai.evaluation.max-completion-tokens`. With AI enabled, invalid values prevent startup. Choose a positive integer supported by the selected model. This setting leaves question generation at 300 tokens. Both operations use the configured model, their own strict JSON schemas, a 30-second timeout and no automatic retries.

| Problem status | Meaning |
| --- | --- |
| 400 | Invalid UUID, malformed JSON, missing, blank, non-string or oversized answer |
| 404 | Question or associated note missing, including deletion during evaluation |
| 409 | Missing rubric, stale note or changed evaluation snapshot. Generate a fresh question. |
| 502 | Provider failure or unusable structured feedback |
| 503 | AI disabled, key missing, rate limited or temporarily unavailable |
| 504 | Provider timeout |

## Schemas and migrations

The runtime pool uses `recall_user`. Hibernate validates mappings against `recall_app`. Flyway connects separately as `recall_migrator` and maintains `recall_history.flyway_schema_history`. Both schemas must already exist. The runtime role has no access to the history schema.

On startup Flyway applies pending migrations. [V1](src/main/resources/db/migration/V1__create_learning_notes.sql) creates `recall_app.learning_notes`. [V2](src/main/resources/db/migration/V2__create_questions.sql) creates `recall_app.questions` with a difficulty check, an index on `note_id` and a cascading foreign key to the note. [V3](src/main/resources/db/migration/V3__create_question_concepts.sql) adds `recall_app.question_concepts` with application-generated UUIDv7 IDs and a cascading foreign key. The unique index on `(question_id, position)` supports ordered lookups and enforces one entry per position from 1 through 5. There is no AI backfill. The migrator's existing default privileges grant the runtime role `SELECT`, `INSERT`, `UPDATE` and `DELETE` on the new table.

Put future migrations in `src/main/resources/db/migration/`. **Explicitly qualify application objects with `recall_app.`** because Flyway's default schema is `recall_history`.

## Integration tests

With Docker running, execute `.\mvnw.cmd clean verify` in PowerShell or `./mvnw clean verify` on Unix. No local Compose database or development passwords are required.

Testcontainers starts a disposable PostgreSQL 18.7 instance on a dynamically mapped port. The test fixture provisions separate logins and schemas. Tests check startup, runtime privileges, Flyway history ownership and all three migrations. A separate disposable container upgrades a populated V2 database to V3 and verifies that the old question survives without a rubric. They exercise all five note operations, atomic question and rubric persistence, constraint failures, snapshot changes and cascade deletion. A second database connection verifies that the note lock blocks competing writes until commit. A missing Docker engine fails the test run.

No OpenAI account or key is needed for tests. MockMvc tests use a mock generator and evaluator to check request handling, transaction boundaries, stale data, verdicts and unchanged database rows. Adapter tests point the actual Spring AI client at a loopback-only HTTP stub with synthetic data. They check the outgoing schema, model, token budget, literal message handling, failure responses, timeouts and request counts. These deterministic tests do not measure live model accuracy, grounding or resistance to prompt injection.

Maven tests and `spring-boot:run` use UTC because the JDBC driver sends the JVM time zone at connection startup. PostgreSQL 18.7 rejected the Windows JVM alias `Asia/Calcutta` in local testing. Use the same VM option for direct IntelliJ JUnit runs or when launching the JAR.
