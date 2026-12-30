package io.github.prattycodes.recall.assessment;

import java.util.regex.Pattern;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.CodePointLength;
import tools.jackson.databind.JsonNode;

public record EvaluateAnswerRequest(@NotBlank @CodePointLength(max = EvaluateAnswerRequest.MAX_LENGTH) String answer) {

    static final int MAX_LENGTH = 4_000;
    private static final Pattern EDGES = Pattern.compile("(?U)\\A\\s++|(?<!\\s)\\s++\\z");

    // Reject non-string JSON values instead of coercing numbers or booleans into answers.
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    static EvaluateAnswerRequest from(JsonNode body) {
        var value = body.path("answer");
        return new EvaluateAnswerRequest(value.isString() ? value.asString() : null);
    }

    public EvaluateAnswerRequest {
        // Keep oversized input intact so validation counts the original whitespace too.
        if (answer != null && answer.codePointCount(0, answer.length()) <= MAX_LENGTH) {
            answer = EDGES.matcher(answer).replaceAll("");
        }
    }
}
