# Recall

Recall is a planned AI-powered learning companion for turning personal notes into active recall practice and scheduled reviews.

## 🚧 Current Status

Recall is currently under active development.

The backend supports learning note management and
AI-powered active recall question generation.

| Feature | Status |
|---|---|
| Monorepo setup | ✅ Completed |
| Spring Boot backend | ✅ Completed |
| PostgreSQL with Docker Compose | ✅ Completed |
| Flyway database migrations | ✅ Completed |
| Database role separation | ✅ Completed |
| Learning Notes CRUD APIs | ✅ Completed |
| Pagination and validation | ✅ Completed |
| Centralized exception handling | ✅ Completed |
| Spring AI integration | ✅ Implemented |
| AI-powered question generation | ✅ Live tested |
| Generated question persistence | 🚧 In Progress |
| AI-powered answer evaluation | 📋 Planned |
| Answer history and feedback | 📋 Planned |
| Knowledge gap identification | 📋 Planned |
| Spaced repetition | 📋 Planned |
| React frontend | 📋 Planned |
| Deployment | 📋 Planned |


## Problem

Saving notes is easy. Working out what you can explain from memory takes more effort. Learners need a way to practise without looking at the answers, compare their understanding with their notes and decide what to revisit next.

## Proposed MVP

1. Create, view, update and delete learning notes.
2. Organise learning notes by topic.
3. Generate questions grounded in selected learning notes.
4. Answer questions in your own words from memory.
5. Evaluate answers using an LLM.
6. Identify correct, missing and misunderstood concepts.
7. Generate relevant follow-up questions.
8. Maintain assessment history.
9. Schedule revision sessions.
10. Track learning progress over time.

## Proposed technology stack

| Area                        | Tools                                 |
| --------------------------- | ------------------------------------- |
| Backend                     | Java 21, Spring Boot, Maven           |
| Frontend                    | React, TypeScript, Vite, Tailwind CSS |
| Persistence                 | PostgreSQL, Spring Data JPA           |
| AI                          | Spring AI, OpenAI API                 |
| Local infrastructure        | Docker Compose                        |
| Backend testing             | JUnit, Mockito                        |
| Version control and hosting | Git, GitHub                           |

## Planned architecture

The React frontend will communicate with a single Spring Boot backend. The backend will be a modular monolith with feature boundaries around responsibilities such as notes, recall practice and revision scheduling. Each module will own its business logic and expose explicit operations to other modules.

The backend will manage persistence in PostgreSQL and make all model calls through Spring AI. API keys will stay on the server.

## Repository structure

| Path         | Purpose                                                |
| ------------ | ------------------------------------------------------ |
| `backend/`   | Future Spring Boot application                         |
| `frontend/`  | Future React application                               |
| `infra/`     | Future local infrastructure configuration              |
| `docs/`      | Future design notes and project documentation          |
| `README.md`  | Project overview and status                            |
| `AGENTS.md`  | Engineering and workflow guidelines                    |
| `.gitignore` | Rules for keeping local and generated files out of Git |

Each directory currently contains only an empty `.gitkeep` so Git can track the structure.

## Possible future enhancements

- PDF, screenshot and voice note ingestion.
- Embeddings and PostgreSQL with pgvector.
- Retrieval-Augmented Generation (RAG).
- Semantic search and cross-topic knowledge retrieval.
- Source citations.
- Adaptive revision scheduling.
- Recurring knowledge gap detection.
- Authentication and multi-user support.
- Knowledge retention heatmaps.
