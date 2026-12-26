CREATE TABLE recall_app.learning_notes (
                                           id UUID PRIMARY KEY,
                                           title VARCHAR(200) NOT NULL,
                                           topic VARCHAR(100) NOT NULL,
                                           content TEXT NOT NULL,
                                           source VARCHAR(500),
                                           created_at TIMESTAMPTZ NOT NULL,
                                           updated_at TIMESTAMPTZ NOT NULL
);