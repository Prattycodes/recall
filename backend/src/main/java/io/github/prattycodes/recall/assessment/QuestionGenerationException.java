package io.github.prattycodes.recall.assessment;

class QuestionGenerationException extends RuntimeException {

    enum Reason {
        DISABLED, TOO_SHORT, TOO_LONG, INVALID_OUTPUT, PROVIDER_FAILURE, UNAVAILABLE, TIMEOUT
    }

    private final Reason reason;

    QuestionGenerationException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    Reason reason() {
        return reason;
    }
}
