package io.github.prattycodes.recall.assessment;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.assessment.EvaluationException.Reason;
import io.github.prattycodes.recall.notes.service.LearningNoteService;

@Component
class EvaluationReader {

    record Snapshot(UUID questionId, UUID noteId, Instant noteUpdatedAt, String noteContent, String question) {
    }

    private final QuestionRepository questions;
    private final LearningNoteService notes;

    EvaluationReader(QuestionRepository questions, LearningNoteService notes) {
        this.questions = questions;
        this.notes = notes;
    }

    // Both reads see the same PostgreSQL snapshot, even if a note is edited or deleted concurrently.
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Snapshot read(UUID questionId) {
        var question = questions.findById(questionId)
                .orElseThrow(() -> new EvaluationException(Reason.NOT_FOUND));
        var note = notes.get(question.getNoteId());
        if (!question.getNoteUpdatedAt().equals(note.updatedAt())) {
            throw new EvaluationException(Reason.NOTE_CHANGED);
        }
        return new Snapshot(question.getId(), note.id(), note.updatedAt(), note.content(), question.getQuestion());
    }
}
