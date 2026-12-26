package io.github.prattycodes.recall.notes.controller;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.prattycodes.recall.notes.dto.CreateLearningNoteRequest;
import io.github.prattycodes.recall.notes.dto.LearningNoteResponse;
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

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidFields(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid note fields.");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail invalidBody() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Expected a JSON note object.");
    }
}
