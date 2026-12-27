package io.github.prattycodes.recall.assessment;

public class QuestionGenerationException extends RuntimeException {

    public enum Reason {
        DISABLED, TOO_SHORT, TOO_LONG, INVALID_OUTPUT, PROVIDER_FAILURE, UNAVAILABLE, TIMEOUT, NOTE_CHANGED
    }

    private final Reason reason;

    public QuestionGenerationException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    Reason reason() {
        return reason;
    }
}
