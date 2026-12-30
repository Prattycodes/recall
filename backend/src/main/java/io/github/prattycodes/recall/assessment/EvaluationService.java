package io.github.prattycodes.recall.assessment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.assessment.EvaluationException.Reason;

@Service
public class EvaluationService {

    private final EvaluationReader reader;
    private final Optional<AnswerEvaluator> evaluator;

    EvaluationService(EvaluationReader reader, Optional<AnswerEvaluator> evaluator) {
        this.reader = reader;
        this.evaluator = evaluator;
    }

    @Transactional(propagation = Propagation.NEVER)
    public EvaluationResponse evaluate(UUID questionId, EvaluateAnswerRequest request) {
        var snapshot = reader.read(questionId);
        var provider = evaluator.orElseThrow(() -> new EvaluationException(Reason.DISABLED));
        var result = provider.evaluate(snapshot.noteContent(), snapshot.question(), request.answer());
        if (result == null || !result.isValid()) {
            throw new EvaluationException(Reason.INVALID_OUTPUT);
        }

        if (!snapshot.equals(reader.read(questionId))) {
            throw new EvaluationException(Reason.NOTE_CHANGED);
        }
        return new EvaluationResponse(snapshot.questionId(), result.verdict(), List.copyOf(result.correctConcepts()),
                List.copyOf(result.missingConcepts()), List.copyOf(result.misconceptions()),
                result.feedback(), result.idealAnswer());
    }
}
