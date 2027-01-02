package io.github.prattycodes.recall.assessment;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.assessment.AnswerEvaluator.ExpectedConcept;
import io.github.prattycodes.recall.assessment.EvaluationException.Reason;
import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;
import io.github.prattycodes.recall.notes.service.LearningNoteService;

@Component
class EvaluationReader {

    record Criterion(UUID rowId, ExpectedConcept expected) {
    }

    record Snapshot(UUID questionId, String question, Difficulty difficulty, Instant createdAt,
                    LearningNoteResponse note, List<Criterion> rubric) {
        List<ExpectedConcept> expectedConcepts() {
            return rubric.stream().map(Criterion::expected).toList();
        }
    }

    private final QuestionRepository questions;
    private final QuestionConceptRepository concepts;
    private final LearningNoteService notes;

    EvaluationReader(QuestionRepository questions, QuestionConceptRepository concepts, LearningNoteService notes) {
        this.questions = questions;
        this.concepts = concepts;
        this.notes = notes;
    }

    // The question, rubric and note must describe one consistent PostgreSQL snapshot.
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Snapshot read(UUID questionId) {
        var question = questions.findById(questionId)
                .orElseThrow(() -> new EvaluationException(Reason.NOT_FOUND));
        var rubric = concepts.findAllByQuestionIdOrderByPositionAsc(questionId).stream()
                .map(row -> new Criterion(row.getId(), ExpectedConcept.atPosition(row.getPosition(), row.getConcept())))
                .toList();
        if (rubric.isEmpty()) {
            throw new EvaluationException(Reason.RUBRIC_UNAVAILABLE);
        }
        var note = notes.get(question.getNoteId());
        if (!question.getNoteUpdatedAt().equals(note.updatedAt())) {
            throw new EvaluationException(Reason.NOTE_CHANGED);
        }
        return new Snapshot(question.getId(), question.getQuestion(), question.getDifficulty(),
                question.getCreatedAt(), note, rubric);
    }
}
