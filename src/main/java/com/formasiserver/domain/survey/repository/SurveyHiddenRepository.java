package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.SurveyHidden;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SurveyHiddenRepository extends JpaRepository<SurveyHidden, Long> {

    boolean existsByUser_UserIdAndSurvey_Id(UUID userId, long surveyId);

    @Query("""
            select hidden.survey.id from SurveyHidden hidden
            where hidden.user.userId = :userId and hidden.survey.id in :surveyIds
            """)
    Set<Long> findHiddenSurveyIds(@Param("userId") UUID userId, @Param("surveyIds") Collection<Long> surveyIds);
}
