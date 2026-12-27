package io.github.prattycodes.recall.assessment;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "questions", schema = "recall_app")
public class Question {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(name = "note_id", nullable = false, updatable = false)
    private UUID noteId;

    @Column(nullable = false, columnDefinition = "text")
    private String question;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty;

    @Column(name = "note_updated_at", nullable = false, updatable = false)
    private Instant noteUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Question() {
    }

    Question(UUID noteId, Instant noteUpdatedAt, String question, Difficulty difficulty) {
        this.noteId = noteId;
        this.noteUpdatedAt = noteUpdatedAt;
        this.question = question;
        this.difficulty = difficulty;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() {
        return id;
    }

    public UUID getNoteId() {
        return noteId;
    }

    public String getQuestion() {
        return question;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Instant getNoteUpdatedAt() {
        return noteUpdatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
