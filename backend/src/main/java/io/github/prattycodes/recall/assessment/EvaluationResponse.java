package io.github.prattycodes.recall.assessment;

import java.util.List;
import java.util.UUID;

public record EvaluationResponse(
        UUID questionId,
        EvaluationVerdict verdict,
        List<String> correctConcepts,
        List<String> missingConcepts,
        List<String> misconceptions,
        String feedback,
        String idealAnswer
) {
}
