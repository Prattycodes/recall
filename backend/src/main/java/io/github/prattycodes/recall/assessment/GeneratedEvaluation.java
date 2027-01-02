package io.github.prattycodes.recall.assessment;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import io.github.prattycodes.recall.assessment.AnswerEvaluator.ExpectedConcept;
import io.github.prattycodes.recall.assessment.EvaluationException.Reason;

public record GeneratedEvaluation(
        Boolean assessable,
        List<ConceptResult> conceptResults,
        List<String> misconceptions,
        String feedback,
        String idealAnswer
) {

    private static final Pattern WORD = Pattern.compile("(?U)\\w+");

    public enum Status {
        COVERED, MISSING
    }

    public record ConceptResult(String conceptId, Status status) {
    }

    Set<String> validatedCoveredIds(List<ExpectedConcept> expected) {
        if (assessable == null || conceptResults == null || conceptResults.size() != expected.size()
                || !validConcepts(misconceptions) || !validText(feedback, 600) || !validText(idealAnswer, 1_000)) {
            throw new EvaluationException(Reason.INVALID_OUTPUT);
        }

        var remaining = new HashSet<String>();
        expected.forEach(concept -> remaining.add(concept.conceptId()));
        if (containsLabel(feedback, remaining) || containsLabel(idealAnswer, remaining)
                || misconceptions.stream().anyMatch(text -> containsLabel(text, remaining))) {
            throw new EvaluationException(Reason.INVALID_OUTPUT);
        }
        var covered = new HashSet<String>();
        for (var result : conceptResults) {
            if (result == null || result.status() == null || !remaining.remove(result.conceptId())) {
                throw new EvaluationException(Reason.INVALID_OUTPUT);
            }
            if (result.status() == Status.COVERED) {
                covered.add(result.conceptId());
            }
        }
        if (!assessable && (!covered.isEmpty() || !misconceptions.isEmpty())) {
            throw new EvaluationException(Reason.INVALID_OUTPUT);
        }
        for (var concept : expected) {
            if (covered.contains(concept.conceptId()) && misconceptions.contains(concept.concept())) {
                throw new EvaluationException(Reason.INVALID_OUTPUT);
            }
        }
        return covered;
    }

    private static boolean containsLabel(String text, Set<String> labels) {
        return WORD.matcher(text).results().anyMatch(match -> labels.contains(match.group()));
    }

    private static boolean validConcepts(List<String> concepts) {
        return concepts != null && concepts.size() <= 5 && concepts.stream().allMatch(text -> validText(text, 160));
    }

    private static boolean validText(String text, int max) {
        return text != null && text.codePointCount(0, text.length()) <= max
                && text.codePoints().anyMatch(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c) && c != 0x85);
    }
}
