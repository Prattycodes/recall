package io.github.prattycodes.recall.notes.controller;

import java.net.URI;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.prattycodes.recall.notes.dto.CreateLearningNoteRequest;
import io.github.prattycodes.recall.notes.dto.LearningNotePageResponse;
import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;
import io.github.prattycodes.recall.notes.dto.UpdateLearningNoteRequest;
import io.github.prattycodes.recall.notes.service.LearningNoteService;

@RestController
@RequestMapping("/api/v1/notes")
public class LearningNoteController {

    private final LearningNoteService service;

    public LearningNoteController(LearningNoteService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<LearningNoteResponse> create(@Valid @RequestBody CreateLearningNoteRequest request) {
        LearningNoteResponse note = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/notes/" + note.id())).body(note);
    }

    @GetMapping("/{id}")
    public LearningNoteResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping
    public LearningNotePageResponse list(
            @RequestParam(defaultValue = "") String topic,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(topic, page, size);
    }

    @PutMapping("/{id}")
    public LearningNoteResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateLearningNoteRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
