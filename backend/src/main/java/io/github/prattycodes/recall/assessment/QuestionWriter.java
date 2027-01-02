package io.github.prattycodes.recall.assessment;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.assessment.QuestionGenerationException.Reason;
import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;
import io.github.prattycodes.recall.notes.service.LearningNoteService;

@Component
public class QuestionWriter {

    private final LearningNoteService notes;
    private final QuestionRepository questions;
    private final QuestionConceptRepository concepts;

    QuestionWriter(LearningNoteService notes, QuestionRepository questions, QuestionConceptRepository concepts) {
        this.notes = notes;
        this.questions = questions;
        this.concepts = concepts;
    }

    @Transactional
    public QuestionResponse save(LearningNoteResponse snapshot, GeneratedQuestion generated) {
        var current = notes.lockForRead(snapshot.id());
        // Record equality checks updatedAt and catches edits even if timestamps coincide.
        if (!current.equals(snapshot)) {
            throw new QuestionGenerationException(Reason.NOTE_CHANGED);
        }

        var saved = questions.save(new Question(snapshot.id(), snapshot.updatedAt(),
                generated.question().strip(), generated.difficulty()));
        int position = 1;
        for (String concept : generated.expectedConcepts()) {
            concepts.save(new QuestionConcept(saved.getId(), concept.strip(), position++));
        }
        return new QuestionResponse(saved.getId(), saved.getNoteId(), saved.getQuestion(),
                saved.getDifficulty(), saved.getCreatedAt());
    }
}
