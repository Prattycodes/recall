package io.github.prattycodes.recall.notes.dto;

import java.time.Instant;
import java.util.UUID;

public record LearningNoteResponse(
        UUID id,
        String title,
        String topic,
        String content,
        String source,
        Instant createdAt,
        Instant updatedAt
) {
}
