package io.github.prattycodes.recall.assessment;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.github.prattycodes.recall.assessment.AnswerEvaluator.ExpectedConcept;
import io.github.prattycodes.recall.assessment.GeneratedEvaluation.ConceptResult;

import static io.github.prattycodes.recall.assessment.GeneratedEvaluation.Status.COVERED;
import static io.github.prattycodes.recall.assessment.GeneratedEvaluation.Status.MISSING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeneratedEvaluationTests {

    private static final List<ExpectedConcept> RUBRIC = List.of(ExpectedConcept.atPosition(2, "Retrieval"));
    private static final List<ConceptResult> FOUND = List.of(new ConceptResult("RUBRIC_ITEM_2", COVERED));
    private static final List<ConceptResult> ABSENT = List.of(new ConceptResult("RUBRIC_ITEM_2", MISSING));

    private void reject(GeneratedEvaluation evaluation) {
        var failure = assertThrows(EvaluationException.class, () -> evaluation.validatedCoveredIds(RUBRIC));
        assertThat(failure.reason()).isEqualTo(EvaluationException.Reason.INVALID_OUTPUT);
    }

    @Test
    void requiresEveryFieldAndACompleteAssessment() {
        reject(new GeneratedEvaluation(null, FOUND, List.of(), "Good", "Recall"));
        reject(new GeneratedEvaluation(true, null, List.of(), "Good", "Recall"));
        reject(new GeneratedEvaluation(true, Collections.singletonList(null), List.of(), "Good", "Recall"));
        reject(new GeneratedEvaluation(true, List.of(new ConceptResult(null, COVERED)), List.of(), "Good", "Recall"));
        reject(new GeneratedEvaluation(true, List.of(new ConceptResult("RUBRIC_ITEM_2", null)), List.of(), "Good", "Recall"));
        reject(new GeneratedEvaluation(true, FOUND, null, "Good", "Recall"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Enter the formula in Excel cell C1.", "You distinguished C1 and C2 proficiency levels."})
    void acceptsLegitimateReferencesInFeedback(String feedback) {
        var rubric = List.of(ExpectedConcept.atPosition(1, "First"), ExpectedConcept.atPosition(2, "Second"));
        var results = List.of(new ConceptResult("RUBRIC_ITEM_1", COVERED), new ConceptResult("RUBRIC_ITEM_2", COVERED));
        var evaluation = new GeneratedEvaluation(true, results, List.of(), feedback, "Explain the distinction.");
        assertThat(evaluation.validatedCoveredIds(rubric)).containsExactlyInAnyOrder("RUBRIC_ITEM_1", "RUBRIC_ITEM_2");
    }

    @Test
    void rejectsInternalLabelsInPublicText() {
        reject(new GeneratedEvaluation(true, FOUND, List.of(), "You covered RUBRIC_ITEM_2.", "Recall"));
        reject(new GeneratedEvaluation(true, FOUND, List.of(), "Good", "Explain RUBRIC_ITEM_2"));
        reject(new GeneratedEvaluation(true, FOUND, List.of("RUBRIC_ITEM_2 was mistaken"), "Good", "Recall"));
    }

    @Test
    void rejectsMissingDuplicateAndUnknownIdentifiers() {
        var rubric = List.of(ExpectedConcept.atPosition(1, "First"), ExpectedConcept.atPosition(2, "Second"));
        var first = new ConceptResult("RUBRIC_ITEM_1", COVERED);
        var unknown = new ConceptResult("RUBRIC_ITEM_3", MISSING);
        for (var results : List.of(List.of(first), List.of(first, first), List.of(first, unknown))) {
            var evaluation = new GeneratedEvaluation(true, results, List.of(), "Try again", "Recall");
            var failure = assertThrows(EvaluationException.class, () -> evaluation.validatedCoveredIds(rubric));
            assertThat(failure.reason()).isEqualTo(EvaluationException.Reason.INVALID_OUTPUT);
        }
    }

    @Test
    void validatesMisconceptionsAndUnicodeBounds() {
        for (var invalid : List.of(Collections.<String>singletonList(null), List.of(" "), List.of("\u00a0"),
                List.of("😀".repeat(161)), Collections.nCopies(6, "concept"))) {
            reject(new GeneratedEvaluation(true, FOUND, invalid, "Try", "Recall"));
        }
        var valid = new GeneratedEvaluation(true, FOUND, Collections.nCopies(5, "😀".repeat(160)),
                "x".repeat(600), "x".repeat(1000));
        assertThat(valid.validatedCoveredIds(RUBRIC)).containsExactly("RUBRIC_ITEM_2");
    }

    @Test
    void requiresBoundedFeedbackAndIdealAnswer() {
        for (String text : new String[] {null, "", "  ", "\u2003", "x".repeat(1001)}) {
            reject(new GeneratedEvaluation(true, FOUND, List.of(), text, "Explain"));
            reject(new GeneratedEvaluation(true, FOUND, List.of(), "Good", text));
        }
        reject(new GeneratedEvaluation(true, FOUND, List.of(), "x".repeat(601), "Ideal"));
    }

    @Test
    void insufficientEvidenceRequiresAllMissingAndNoMisconceptions() {
        reject(new GeneratedEvaluation(false, FOUND, List.of(), "No evidence", "Recall"));
        reject(new GeneratedEvaluation(false, ABSENT, List.of("Error"), "No evidence", "Recall"));
        reject(new GeneratedEvaluation(false, ABSENT, List.of(), " ", "Recall"));
        assertThat(new GeneratedEvaluation(false, ABSENT, List.of(), "No evidence", "Recall")
                .validatedCoveredIds(RUBRIC)).isEmpty();
    }
}
