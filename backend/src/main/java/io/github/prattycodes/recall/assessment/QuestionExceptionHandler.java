package io.github.prattycodes.recall.assessment;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import io.github.prattycodes.recall.notes.exception.LearningNoteNotFoundException;

@RestControllerAdvice(assignableTypes = QuestionController.class)
class QuestionExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail invalidId() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Note ID must be a UUID.");
    }

    @ExceptionHandler(LearningNoteNotFoundException.class)
    ProblemDetail notFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Learning note not found.");
    }

    @ExceptionHandler(QuestionGenerationException.class)
    ProblemDetail generationFailed(QuestionGenerationException exception) {
        return switch (exception.reason()) {
            case NOTE_CHANGED -> ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                    "The note changed during question generation. Generate a new question for the updated note.");
            case TOO_SHORT -> ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Note content must contain at least 20 non-whitespace characters.");
            case TOO_LONG -> ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Question generation accepts at most 8,000 characters of note content.");
            case DISABLED -> ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                    "Question generation is disabled.");
            case UNAVAILABLE -> ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                    "Question generation is temporarily unavailable.");
            case TIMEOUT -> ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT,
                    "Question generation timed out.");
            case INVALID_OUTPUT, PROVIDER_FAILURE -> ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                    "The provider could not generate a usable question.");
        };
    }
}
