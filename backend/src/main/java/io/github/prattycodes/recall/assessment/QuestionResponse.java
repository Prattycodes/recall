package io.github.prattycodes.recall.assessment;

import java.time.Instant;
import java.util.UUID;

public record QuestionResponse(UUID questionId, UUID noteId, String question, Difficulty difficulty, Instant createdAt) {
}
