package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.Survey;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SurveyRepository extends JpaRepository<Survey, Long>, SurveyQueryRepository {

    List<Survey> findAllByUser_UserIdOrderByCreatedAtDescIdDesc(UUID userId);

    Optional<Survey> findByIdAndUser_UserId(long id, UUID userId);

    @Modifying
    @Query("""
            update Survey survey set survey.lastViewedResponseSubmittedAt = :submittedAt
            where survey.id = :id and (survey.lastViewedResponseSubmittedAt is null
                or survey.lastViewedResponseSubmittedAt < :submittedAt)
            """)
    void advanceViewedResponse(@Param("id") long id, @Param("submittedAt") Instant submittedAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Survey> findForUpdateById(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Survey> findForUpdateByIdAndUser_UserId(long id, UUID userId);
}
