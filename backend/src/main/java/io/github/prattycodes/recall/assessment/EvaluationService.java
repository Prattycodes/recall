package io.github.prattycodes.recall.assessment;

import java.util.ArrayList;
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
        var expected = snapshot.expectedConcepts();
        var result = provider.evaluate(snapshot.note().content(), snapshot.question(), expected, request.answer());
        if (result == null) {
            throw new EvaluationException(Reason.INVALID_OUTPUT);
        }
        var covered = result.validatedCoveredIds(expected);

        if (!snapshot.equals(reader.read(questionId))) {
            throw new EvaluationException(Reason.SNAPSHOT_CHANGED);
        }
        var correct = new ArrayList<String>();
        var missing = new ArrayList<String>();
        for (var concept : expected) {
            if (covered.contains(concept.conceptId())) {
                correct.add(concept.concept());
            }
            else {
                missing.add(concept.concept());
            }
        }
        var verdict = EvaluationVerdictCalculator.calculate(result.assessable(), expected.size(),
                covered.size(), !result.misconceptions().isEmpty());
        return new EvaluationResponse(snapshot.questionId(), verdict, List.copyOf(correct), List.copyOf(missing),
                List.copyOf(result.misconceptions()), result.feedback(), result.idealAnswer());
    }
}
