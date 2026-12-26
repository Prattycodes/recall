package io.github.prattycodes.recall.notes.dto;

import java.time.Instant;
import java.util.UUID;

public record LearningNoteSummaryResponse(
        UUID id,
        String title,
        String topic,
        Instant updatedAt
) {
}
