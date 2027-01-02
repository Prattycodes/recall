package io.github.prattycodes.recall.assessment;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class GeneratedQuestionTests {

    @ParameterizedTest
    @ValueSource(strings = {"What\0changed?", "\u00a0\u202f", " \t\u0085\u2003"})
    void rejectsEmbeddedNullsAndUnicodeWhitespaceOnlyQuestions(String text) {
        assertThat(new GeneratedQuestion(text, Difficulty.EASY, List.of("Concept")).isValid()).isFalse();
    }

    @Test
    void acceptsExactlyFiveHundredCodePoints() {
        String text = "😀".repeat(499) + "?";
        assertThat(new GeneratedQuestion(text, Difficulty.EASY, List.of("Concept")).isValid()).isTrue();
    }

    @Test
    void rejectsFiveHundredAndOneCodePoints() {
        String text = "😀".repeat(500) + "?";
        assertThat(new GeneratedQuestion(text, Difficulty.EASY, List.of("Concept")).isValid()).isFalse();
    }
}
