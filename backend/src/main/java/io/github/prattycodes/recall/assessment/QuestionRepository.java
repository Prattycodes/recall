package io.github.prattycodes.recall.assessment;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface QuestionRepository extends JpaRepository<Question, UUID> {
}
