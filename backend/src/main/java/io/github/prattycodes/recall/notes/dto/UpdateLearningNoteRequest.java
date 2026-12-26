package io.github.prattycodes.recall.notes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateLearningNoteRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 100) String topic,
        @NotBlank @Size(max = 20000) String content,
        @Size(max = 500) String source
) {
}
