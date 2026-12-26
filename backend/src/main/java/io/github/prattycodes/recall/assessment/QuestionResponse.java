package io.github.prattycodes.recall.assessment;

import java.util.UUID;

public record QuestionResponse(UUID noteId, String question, Difficulty difficulty) {
}
