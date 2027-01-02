package io.github.prattycodes.recall.assessment;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public record GeneratedQuestion(String question, Difficulty difficulty, List<String> expectedConcepts) {

    private static final Pattern WHITESPACE = Pattern.compile("(?U)[\\s\\p{javaWhitespace}]+");

    boolean isValid() {
        if (question == null || question.isEmpty() || question.indexOf('\0') >= 0
                || question.codePointCount(0, question.length()) > 500 || WHITESPACE.matcher(question).matches()
                || difficulty == null
                || expectedConcepts == null || expectedConcepts.isEmpty() || expectedConcepts.size() > 5) {
            return false;
        }
        var seen = new HashSet<String>();
        for (String concept : expectedConcepts) {
            if (concept == null || concept.indexOf('\0') >= 0 || concept.codePointCount(0, concept.length()) > 160) {
                return false;
            }
            String normalized = Normalizer.normalize(concept, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
            String key = WHITESPACE.matcher(normalized).replaceAll(" ").strip();
            if (key.isEmpty() || !seen.add(key)) {
                return false;
            }
        }
        return true;
    }
}
