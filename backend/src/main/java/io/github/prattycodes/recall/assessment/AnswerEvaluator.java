package io.github.prattycodes.recall.assessment;

import java.util.List;

public interface AnswerEvaluator {

    record ExpectedConcept(String conceptId, String concept) {
        static ExpectedConcept atPosition(int position, String concept) {
            return new ExpectedConcept("RUBRIC_ITEM_" + position, concept);
        }
    }

    GeneratedEvaluation evaluate(String noteContent, String question, List<ExpectedConcept> expectedConcepts,
                                 String answer);
}
