package io.github.prattycodes.recall.notes.exception;

public class LearningNoteNotFoundException extends RuntimeException {

    public LearningNoteNotFoundException() {
        super("Learning note not found.");
    }
}
