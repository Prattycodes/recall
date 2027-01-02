package io.github.prattycodes.recall.assessment;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface QuestionConceptRepository extends JpaRepository<QuestionConcept, UUID> {

    List<QuestionConcept> findAllByQuestionIdOrderByPositionAsc(UUID questionId);
}
