package io.github.prattycodes.recall.assessment;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import io.github.prattycodes.recall.assessment.QuestionGenerationException.Reason;
import io.github.prattycodes.recall.notes.service.LearningNoteService;

@Service
public class QuestionService {

    private final LearningNoteService notes;
    private final Optional<QuestionGenerator> generator;
    private final QuestionWriter writer;

    public QuestionService(LearningNoteService notes, Optional<QuestionGenerator> generator, QuestionWriter writer) {
        this.notes = notes;
        this.generator = generator;
        this.writer = writer;
    }

    @Transactional(propagation = Propagation.NEVER)
    public QuestionResponse generate(UUID noteId) {
        // The Notes read transaction ends before the provider call.
        var note = notes.get(noteId);
        var provider = generator.orElseThrow(() -> new QuestionGenerationException(Reason.DISABLED));
        String content = note.content();
        if (content.length() > 8_000) {
            throw new QuestionGenerationException(Reason.TOO_LONG);
        }
        if (content.codePoints().filter(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c)).count() < 20) {
            throw new QuestionGenerationException(Reason.TOO_SHORT);
        }

        GeneratedQuestion result = provider.generate(note.title(), note.topic(), content);
        if (result == null || result.question() == null || result.question().isBlank()
                || result.question().length() > 500 || result.difficulty() == null) {
            throw new QuestionGenerationException(Reason.INVALID_OUTPUT);
        }
        return writer.save(note, result);
    }
}
