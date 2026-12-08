package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.SurveyResponse;
import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SurveyResponseRepository extends JpaRepository<SurveyResponse, Long> {

    default List<StatusCount> countRecruitmentByStatus(long surveyId, Instant now) {
        return countRecruitmentForSurveys(List.of(surveyId), now);
    }

    @Query("""
            select response.survey.id as surveyId, response.status as status, count(response) as count
            from SurveyResponse response
            where response.survey.id in :surveyIds
                and (response.status = CONFIRMED
                    or (response.status = IN_PROGRESS and response.expiresAt > :now))
            group by response.survey.id, response.status
            """)
    List<StatusCount> countRecruitmentForSurveys(@Param("surveyIds") Collection<Long> surveyIds,
            @Param("now") Instant now);

    @Query("""
            select s.id from Survey s
            where s.id in :surveyIds and exists (
                select 1 from SurveyResponse response
                where response.user = s.user and response.survey.user.userId = :ownerId
                    and response.status = CONFIRMED
            )
            """)
    Set<Long> findSurveyIdsByAuthorsWhoAnswered(@Param("surveyIds") Collection<Long> surveyIds,
            @Param("ownerId") UUID ownerId);

    @Modifying
    @Query("""
            update SurveyResponse response set response.closeRefundPending = true
            where response.survey.id = :surveyId and response.status = IN_PROGRESS and response.expiresAt > :now
            """)
    void retainActiveSlotsOnClose(@Param("surveyId") long surveyId, @Param("now") Instant now);

    @Query("""
            select distinct response.survey.id from SurveyResponse response
            where response.closeRefundPending = true and response.expiresAt <= :now
            """)
    List<Long> findSurveyIdsWithExpiredCloseRefunds(@Param("now") Instant now);

    @Query("""
            select response from SurveyResponse response
            where response.survey.id = :surveyId and response.closeRefundPending = true and response.expiresAt <= :now
            order by response.expiresAt, response.id
            """)
    List<SurveyResponse> findExpiredCloseRefunds(@Param("surveyId") long surveyId, @Param("now") Instant now);

    long countBySurvey_IdAndCloseRefundPendingTrueAndExpiresAtLessThanEqual(long surveyId, Instant now);

    @Modifying(flushAutomatically = true)
    @Query("""
            update SurveyResponse response set response.closeRefundPending = false
            where response.survey.id = :surveyId and response.closeRefundPending = true
            """)
    void clearCloseRefundsOnReopen(@Param("surveyId") long surveyId);

    @Query("""
            select response from SurveyResponse response
            join fetch response.survey
            where response.user.userId = :userId
            """)
    List<SurveyResponse> findHistoryByUserId(@Param("userId") UUID userId);

    @Query("""
            select response from SurveyResponse response
            join fetch response.user
            where response.survey.id = :surveyId and response.status = CONFIRMED and response.submittedAt is not null
            order by response.submittedAt desc, response.id desc
            """)
    List<SurveyResponse> findReceivedResponses(@Param("surveyId") long surveyId);

    @Query("""
            select coalesce(sum(case when response.status = CONFIRMED then response.paidMinutes
                else response.survey.durationMinutes end), 0)
            from SurveyResponse response
            where response.user.userId = :userId
                and ((response.status = CONFIRMED and response.submittedAt >= :dayStart
                    and response.submittedAt < :nextDayStart)
                    or (response.status = IN_PROGRESS and response.expiresAt > :now))
            """)
    long sumEarnedAndInProgressMinutes(@Param("userId") UUID userId, @Param("dayStart") Instant dayStart,
            @Param("nextDayStart") Instant nextDayStart, @Param("now") Instant now);

    @Query("""
            select response.survey.id as surveyId, coalesce(sum(response.paidMinutes), 0) as minutes
            from SurveyResponse response
            where response.user.userId = :userId and response.status = CONFIRMED
                and response.submittedAt >= :dayStart and response.submittedAt < :nextDayStart
            group by response.survey.id
            """)
    List<EarnedMinutes> findEarnedMinutesBySurvey(@Param("userId") UUID userId,
            @Param("dayStart") Instant dayStart, @Param("nextDayStart") Instant nextDayStart);

    Optional<SurveyResponse> findByIdAndSurvey_IdAndUser_UserId(long id, long surveyId, UUID userId);

    Optional<SurveyResponse> findByIdAndSurvey_IdAndStatus(long id, long surveyId, SurveyResponseStatus status);

    Optional<SurveyResponse> findFirstBySurvey_IdAndUser_UserIdAndStatusOrderByIdDesc(
            long surveyId, UUID userId, SurveyResponseStatus status);

    Optional<SurveyResponse> findFirstBySurvey_IdAndUser_UserIdAndStatusAndExpiresAtAfterOrderByIdDesc(
            long surveyId, UUID userId, SurveyResponseStatus status, Instant now);

    Optional<SurveyResponse> findFirstBySurvey_IdAndUser_UserIdOrderByIdDesc(long surveyId, UUID userId);

    interface StatusCount {

        long getSurveyId();

        SurveyResponseStatus getStatus();

        long getCount();
    }

    interface EarnedMinutes {

        long getSurveyId();

        long getMinutes();
    }
}
