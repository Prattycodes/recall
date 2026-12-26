package io.github.prattycodes.recall.notes.dto;

import java.util.List;

public record LearningNotePageResponse(
        List<LearningNoteSummaryResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
}
