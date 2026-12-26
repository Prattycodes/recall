package io.github.prattycodes.recall.notes.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.prattycodes.recall.notes.entity.LearningNote;

public interface LearningNoteRepository extends JpaRepository<LearningNote, UUID> {
}
