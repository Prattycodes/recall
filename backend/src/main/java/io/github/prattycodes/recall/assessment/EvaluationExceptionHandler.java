package io.github.prattycodes.recall.assessment;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import io.github.prattycodes.recall.notes.exception.LearningNoteNotFoundException;

@RestControllerAdvice(assignableTypes = EvaluationController.class)
class EvaluationExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail invalidBody() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Expected a JSON answer object.");
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ProblemDetail invalidParameter(HandlerMethodValidationException exception) {
        if (exception.getParameterValidationResults().stream()
                .anyMatch(result -> result.getMethodParameter().hasParameterAnnotation(PathVariable.class))) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Question ID must be a UUID.");
        }
        return invalidAnswer();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidAnswer() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid answer.");
        problem.setProperty("errors", Map.of("answer", "Provide nonblank text of at most 4,000 Unicode code points."));
        return problem;
    }

    @ExceptionHandler(LearningNoteNotFoundException.class)
    ProblemDetail notFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Question or learning note not found.");
    }

    @ExceptionHandler(EvaluationException.class)
    ProblemDetail evaluationFailed(EvaluationException exception) {
        return switch (exception.reason()) {
            case NOT_FOUND -> notFound();
            case RUBRIC_UNAVAILABLE -> {
                var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                        "This question has no grading rubric. Generate a fresh question to evaluate an answer.");
                problem.setProperty("code", "QUESTION_RUBRIC_UNAVAILABLE");
                yield problem;
            }
            case SNAPSHOT_CHANGED -> ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                    "The question or its grading criteria changed during evaluation. Generate a fresh question.");
            case NOTE_CHANGED -> ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                    "The learning note has changed. Generate a new question for the updated note.");
            case DISABLED -> ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                    "Answer evaluation is disabled.");
            case UNAVAILABLE -> ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                    "Answer evaluation is temporarily unavailable.");
            case TIMEOUT -> ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT,
                    "Answer evaluation timed out.");
            case INVALID_OUTPUT, PROVIDER_FAILURE -> ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                    "The provider could not produce a usable evaluation.");
        };
    }
}
