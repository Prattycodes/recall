package io.github.prattycodes.recall.assessment;

final class EvaluationVerdictCalculator {

    private EvaluationVerdictCalculator() {
    }

    static EvaluationVerdict calculate(boolean assessable, int total, int covered, boolean hasMisconceptions) {
        if (total < 1 || covered < 0 || covered > total) {
            throw new IllegalArgumentException("Invalid rubric or coverage count");
        }
        if (!assessable) {
            return EvaluationVerdict.INSUFFICIENT_ANSWER;
        }
        if (covered == total && !hasMisconceptions) {
            return EvaluationVerdict.CORRECT;
        }
        return covered > 0 ? EvaluationVerdict.PARTIALLY_CORRECT : EvaluationVerdict.INCORRECT;
    }
}
