package io.github.prattycodes.recall.assessment;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.assessment.QuestionGenerationException.Reason;
import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;
import io.github.prattycodes.recall.notes.service.LearningNoteService;

@Component
class QuestionWriter {

    private final LearningNoteService notes;
    private final QuestionRepository questions;

    QuestionWriter(LearningNoteService notes, QuestionRepository questions) {
        this.notes = notes;
        this.questions = questions;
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
        return new QuestionResponse(saved.getId(), saved.getNoteId(), saved.getQuestion(),
                saved.getDifficulty(), saved.getCreatedAt());
    }
}
