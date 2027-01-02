package io.github.prattycodes.recall.assessment;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "question_concepts", schema = "recall_app")
class QuestionConcept {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(name = "question_id", nullable = false, updatable = false)
    private UUID questionId;

    @Column(nullable = false, columnDefinition = "text")
    private String concept;

    @Column(nullable = false)
    private int position;

    protected QuestionConcept() {
    }

    QuestionConcept(UUID questionId, String concept, int position) {
        this.questionId = questionId;
        this.concept = concept;
        this.position = position;
    }

    UUID getId() {
        return id;
    }

    String getConcept() {
        return concept;
    }

    int getPosition() {
        return position;
    }
}
