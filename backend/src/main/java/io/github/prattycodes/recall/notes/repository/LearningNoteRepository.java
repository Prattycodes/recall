package io.github.prattycodes.recall.notes.repository;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import io.github.prattycodes.recall.notes.dto.LearningNoteSummaryResponse;
import io.github.prattycodes.recall.notes.entity.LearningNote;

public interface LearningNoteRepository extends JpaRepository<LearningNote, UUID> {

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select n from LearningNote n where n.id = :id")
    Optional<LearningNote> findForShare(@Param("id") UUID id);

    @Query("""
            select new io.github.prattycodes.recall.notes.dto.LearningNoteSummaryResponse(
                n.id, n.title, n.topic, n.updatedAt)
            from LearningNote n
            where :topic = '' or lower(n.topic) = lower(:topic)
            order by n.updatedAt desc, n.id desc
            """)
    Page<LearningNoteSummaryResponse> findSummaries(@Param("topic") String topic, Pageable pageable);
}
