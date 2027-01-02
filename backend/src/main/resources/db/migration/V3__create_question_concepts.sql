CREATE TABLE recall_app.question_concepts (
    id UUID PRIMARY KEY,
    question_id UUID NOT NULL REFERENCES recall_app.questions (id) ON DELETE CASCADE,
    concept TEXT NOT NULL,
    position INTEGER NOT NULL,
    CONSTRAINT question_concepts_text_check CHECK (char_length(concept) <= 160 AND concept ~ '[^[:space:]]'),
    CONSTRAINT question_concepts_position_check CHECK (position BETWEEN 1 AND 5),
    CONSTRAINT question_concepts_question_position_key UNIQUE (question_id, position)
);
