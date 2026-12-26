package io.github.prattycodes.recall.notes.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.notes.dto.CreateLearningNoteRequest;
import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;
import io.github.prattycodes.recall.notes.entity.LearningNote;
import io.github.prattycodes.recall.notes.repository.LearningNoteRepository;

@Service
public class LearningNoteService {

    private final LearningNoteRepository repository;

    public LearningNoteService(LearningNoteRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public LearningNoteResponse create(CreateLearningNoteRequest request) {
        String source = request.source();
        LearningNote note = new LearningNote(
                request.title().strip(),
                request.topic().strip(),
                request.content(),
                source == null || source.isBlank() ? null : source.strip()
        );

        LearningNote saved = repository.save(note);
        return new LearningNoteResponse(
                saved.getId(),
                saved.getTitle(),
                saved.getTopic(),
                saved.getContent(),
                saved.getSource(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }
}
