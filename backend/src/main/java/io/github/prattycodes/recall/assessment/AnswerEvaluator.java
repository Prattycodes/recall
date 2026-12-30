package io.github.prattycodes.recall.assessment;

public interface AnswerEvaluator {

    GeneratedEvaluation evaluate(String noteContent, String question, String answer);
}
