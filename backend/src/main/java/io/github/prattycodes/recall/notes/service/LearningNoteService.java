package io.github.prattycodes.recall.notes.service;

import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.notes.dto.CreateLearningNoteRequest;
import io.github.prattycodes.recall.notes.dto.LearningNotePageResponse;
import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;
import io.github.prattycodes.recall.notes.dto.UpdateLearningNoteRequest;
import io.github.prattycodes.recall.notes.entity.LearningNote;
import io.github.prattycodes.recall.notes.exception.InvalidPaginationException;
import io.github.prattycodes.recall.notes.exception.LearningNoteNotFoundException;
import io.github.prattycodes.recall.notes.repository.LearningNoteRepository;

@Service
public class LearningNoteService {

    private final LearningNoteRepository repository;

    public LearningNoteService(LearningNoteRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public LearningNoteResponse create(CreateLearningNoteRequest request) {
        var note = new LearningNote(request.title(), request.topic(), request.content(), request.source());
        return toResponse(repository.save(note));
    }

    @Transactional(readOnly = true)
    public LearningNoteResponse get(UUID id) {
        return toResponse(requireNote(id));
    }

    // The caller must hold the lock through its dependent write.
    @Transactional(propagation = Propagation.MANDATORY)
    public LearningNoteResponse lockForRead(UUID id) {
        return toResponse(repository.findForShare(id).orElseThrow(LearningNoteNotFoundException::new));
    }

    @Transactional(readOnly = true)
    public LearningNotePageResponse list(String topic, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidPaginationException("Page must be non-negative and size must be between 1 and 100.");
        }
        long offset = (long) page * size;
        if (offset > Integer.MAX_VALUE) {
            throw new InvalidPaginationException("Page offset exceeds the supported range.");
        }

        var notes = repository.findSummaries(topic.strip(), PageRequest.of(page, size));
        // Avoid overflowing page + 1 at the largest valid JPA offset.
        boolean hasNext = offset + size < notes.getTotalElements();
        return new LearningNotePageResponse(
                notes.getContent(), page, size, notes.getTotalElements(), notes.getTotalPages(), hasNext);
    }

    @Transactional
    public LearningNoteResponse update(UUID id, UpdateLearningNoteRequest request) {
        LearningNote note = requireNote(id);
        note.replaceDetails(request.title(), request.topic(), request.content(), request.source());
        // Run @PreUpdate for dirty entities before reading the response timestamp.
        repository.flush();
        return toResponse(note);
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(requireNote(id));
    }

    private LearningNote requireNote(UUID id) {
        return repository.findById(id).orElseThrow(LearningNoteNotFoundException::new);
    }

    private static LearningNoteResponse toResponse(LearningNote note) {
        return new LearningNoteResponse(
                note.getId(), note.getTitle(), note.getTopic(), note.getContent(),
                note.getSource(), note.getCreatedAt(), note.getUpdatedAt()
        );
    }
}
