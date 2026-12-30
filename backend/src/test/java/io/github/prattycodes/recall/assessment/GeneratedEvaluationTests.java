package io.github.prattycodes.recall.assessment;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static io.github.prattycodes.recall.assessment.EvaluationVerdict.CORRECT;
import static io.github.prattycodes.recall.assessment.EvaluationVerdict.INCORRECT;
import static io.github.prattycodes.recall.assessment.EvaluationVerdict.INSUFFICIENT_ANSWER;
import static io.github.prattycodes.recall.assessment.EvaluationVerdict.PARTIALLY_CORRECT;
import static org.assertj.core.api.Assertions.assertThat;

class GeneratedEvaluationTests {

    private static final List<String> FOUND = List.of("Retrieval");
    private static final List<String> EMPTY = List.of();

    @Test
    void rejectsMissingFieldsAndInvalidConceptsInEveryList() {
        assertThat(new GeneratedEvaluation(null, FOUND, EMPTY, EMPTY, "Good", "Recall").isValid()).isFalse();
        List<List<String>> invalid = Arrays.asList(null, Collections.singletonList(null), List.of(" "),
                List.of("\u00a0"), List.of("x".repeat(161)), Collections.nCopies(6, "concept"));
        for (var list : invalid) {
            assertThat(new GeneratedEvaluation(CORRECT, list, EMPTY, EMPTY, "Good", "Recall").isValid()).isFalse();
            assertThat(new GeneratedEvaluation(INCORRECT, EMPTY, list, EMPTY, "Try", "Recall").isValid()).isFalse();
            assertThat(new GeneratedEvaluation(INCORRECT, EMPTY, EMPTY, list, "Try", "Recall").isValid()).isFalse();
        }
    }

    @Test
    void requiresBoundedFeedbackAndIdealAnswer() {
        for (String text : new String[] {null, "", "  ", "\u2003", "x".repeat(1001)}) {
            assertThat(new GeneratedEvaluation(CORRECT, FOUND, EMPTY, EMPTY, text, "Explain").isValid()).isFalse();
            assertThat(new GeneratedEvaluation(CORRECT, FOUND, EMPTY, EMPTY, "Good", text).isValid()).isFalse();
        }
        assertThat(new GeneratedEvaluation(CORRECT, FOUND, EMPTY, EMPTY, "x".repeat(601), "Ideal").isValid()).isFalse();
        assertThat(new GeneratedEvaluation(CORRECT, Collections.nCopies(5, "😀".repeat(160)), EMPTY, EMPTY,
                "x".repeat(600), "x".repeat(1000)).isValid()).isTrue();
    }

    @Test
    void distinguishesIncorrectAttemptsFromPartialUnderstanding() {
        var missing = List.of("Practice");
        assertThat(new GeneratedEvaluation(INCORRECT, FOUND, missing, EMPTY, "Try", "Recall").isValid()).isFalse();
        assertThat(new GeneratedEvaluation(PARTIALLY_CORRECT, FOUND, missing, EMPTY, "Try", "Recall").isValid()).isTrue();
        assertThat(new GeneratedEvaluation(INCORRECT, EMPTY, missing, EMPTY, "Try", "Recall").isValid()).isTrue();
    }

    @Test
    void insufficientEvidenceAllowsOmissionsButNoMisconceptions() {
        String feedback = "There is no explanation to assess.";
        assertThat(new GeneratedEvaluation(INSUFFICIENT_ANSWER, EMPTY, EMPTY, FOUND, feedback, "Recall").isValid())
                .isFalse();
        assertThat(new GeneratedEvaluation(INSUFFICIENT_ANSWER, EMPTY, FOUND, EMPTY, feedback, "Recall").isValid())
                .isTrue();
        assertThat(new GeneratedEvaluation(INSUFFICIENT_ANSWER, EMPTY, EMPTY, EMPTY, feedback, "Recall").isValid())
                .isTrue();
        assertThat(new GeneratedEvaluation(INSUFFICIENT_ANSWER, EMPTY, EMPTY, EMPTY, " ", "Recall").isValid())
                .isFalse();
    }

    @Test
    void requiresEvidenceForCorrectAndPartiallyCorrectVerdicts() {
        assertThat(new GeneratedEvaluation(CORRECT, EMPTY, EMPTY, EMPTY, "Good", "Recall").isValid()).isFalse();
        assertThat(new GeneratedEvaluation(CORRECT, FOUND, EMPTY, FOUND, "Good", "Recall").isValid()).isFalse();
        assertThat(new GeneratedEvaluation(PARTIALLY_CORRECT, EMPTY, FOUND, EMPTY, "Try", "Recall").isValid()).isFalse();
        assertThat(new GeneratedEvaluation(PARTIALLY_CORRECT, FOUND, FOUND, EMPTY, "Try", "Recall").isValid()).isFalse();
        assertThat(new GeneratedEvaluation(PARTIALLY_CORRECT, FOUND, EMPTY, FOUND, "Try", "Recall").isValid()).isFalse();
        assertThat(new GeneratedEvaluation(PARTIALLY_CORRECT, FOUND, EMPTY, List.of("Rereading"),
                "Try", "Recall").isValid()).isTrue();
    }
}
