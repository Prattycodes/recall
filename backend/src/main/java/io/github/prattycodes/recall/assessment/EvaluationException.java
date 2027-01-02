package io.github.prattycodes.recall.assessment;

public class EvaluationException extends RuntimeException {

    public enum Reason {
        NOT_FOUND, NOTE_CHANGED, RUBRIC_UNAVAILABLE, SNAPSHOT_CHANGED,
        DISABLED, INVALID_OUTPUT, PROVIDER_FAILURE, UNAVAILABLE, TIMEOUT
    }

    private final Reason reason;

    public EvaluationException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    Reason reason() {
        return reason;
    }
}
