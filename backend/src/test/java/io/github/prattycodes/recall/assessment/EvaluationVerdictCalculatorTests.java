package io.github.prattycodes.recall.assessment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EvaluationVerdictCalculatorTests {

    @ParameterizedTest
    @CsvSource({
            "false, 2, 0, false, INSUFFICIENT_ANSWER",
            "true,  2, 2, false, CORRECT",
            "true,  2, 1, false, PARTIALLY_CORRECT",
            "true,  2, 2, true,  PARTIALLY_CORRECT",
            "true,  2, 1, true,  PARTIALLY_CORRECT",
            "true,  2, 0, false, INCORRECT",
            "true,  2, 0, true,  INCORRECT"
    })
    void calculatesFromValidatedCoverage(boolean assessable, int total, int covered,
                                         boolean hasMisconceptions, EvaluationVerdict expected) {
        assertThat(EvaluationVerdictCalculator.calculate(assessable, total, covered, hasMisconceptions))
                .isEqualTo(expected);
    }

    @Test
    void rejectsAnEmptyRubricEvenForAnUnassessableAnswer() {
        assertThrows(IllegalArgumentException.class, () -> EvaluationVerdictCalculator.calculate(false, 0, 0, false));
    }

    @ParameterizedTest
    @CsvSource({"2, -1", "2, 3", "-1, 0"})
    void rejectsInvalidCounts(int total, int covered) {
        assertThrows(IllegalArgumentException.class,
                () -> EvaluationVerdictCalculator.calculate(true, total, covered, false));
    }
}
