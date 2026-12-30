package io.github.prattycodes.recall.assessment;

import java.util.Collections;
import java.util.List;

public record GeneratedEvaluation(
        EvaluationVerdict verdict,
        List<String> correctConcepts,
        List<String> missingConcepts,
        List<String> misconceptions,
        String feedback,
        String idealAnswer
) {

    boolean isValid() {
        if (verdict == null || !validConcepts(correctConcepts) || !validConcepts(missingConcepts)
                || !validConcepts(misconceptions) || !validText(feedback, 600) || !validText(idealAnswer, 1_000)) {
            return false;
        }

        if (!Collections.disjoint(correctConcepts, missingConcepts)
                || !Collections.disjoint(correctConcepts, misconceptions)) {
            return false;
        }

        boolean hasCorrect = !correctConcepts.isEmpty();
        boolean hasGap = !missingConcepts.isEmpty() || !misconceptions.isEmpty();
        return switch (verdict) {
            case CORRECT -> hasCorrect && !hasGap;
            case PARTIALLY_CORRECT -> hasCorrect && hasGap;
            case INCORRECT -> !hasCorrect && hasGap;
            case INSUFFICIENT_ANSWER -> !hasCorrect && misconceptions.isEmpty();
        };
    }

    private static boolean validConcepts(List<String> concepts) {
        return concepts != null && concepts.size() <= 5 && concepts.stream().allMatch(text -> validText(text, 160));
    }

    private static boolean validText(String text, int max) {
        return text != null && text.codePointCount(0, text.length()) <= max
                && text.codePoints().anyMatch(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c) && c != 0x85);
    }
}
