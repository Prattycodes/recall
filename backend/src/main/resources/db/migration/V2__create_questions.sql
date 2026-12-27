CREATE TABLE recall_app.questions (
    id UUID PRIMARY KEY,
    note_id UUID NOT NULL REFERENCES recall_app.learning_notes (id) ON DELETE CASCADE,
    question TEXT NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    note_updated_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT questions_difficulty_check CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD'))
);

CREATE INDEX questions_note_id_idx ON recall_app.questions (note_id);
