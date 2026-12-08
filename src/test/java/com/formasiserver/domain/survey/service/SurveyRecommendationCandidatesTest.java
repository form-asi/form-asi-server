package com.formasiserver.domain.survey.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.formasiserver.domain.survey.entity.HomeRecommendation;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyHidden;
import com.formasiserver.domain.survey.service.SurveyRecommendationCandidates.Candidate;
import com.formasiserver.domain.user.dto.response.UserProfileResponse;
import com.formasiserver.domain.user.entity.User;
import com.formasiserver.domain.user.entity.profile.Field;
import com.formasiserver.domain.user.entity.profile.Gender;
import com.formasiserver.domain.user.entity.profile.Occupation;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class SurveyRecommendationCandidatesTest {

    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");
    private static final OffsetDateTime EARLY = OffsetDateTime.parse("2026-12-07T03:00:00Z");
    private static final OffsetDateTime LATE = EARLY.plusHours(1);
    private static final UserProfileResponse PROFILE = new UserProfileResponse(
            null, 26, Gender.FEMALE, Occupation.EMPLOYEE, null, List.of(Field.DESIGN, Field.SOFTWARE_DEVELOPMENT),
            null, null, null, null, null, null, null, null, null, List.of(), null);

    @Autowired
    private SurveyRecommendationCandidates candidates;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void appliesEveryRankingCriterionInOrder() {
        UUID viewer = member();
        UUID author = member();
        UUID reciprocalAuthor = member();
        long own = survey(viewer, "OPEN", 10, EARLY);
        response(own, reciprocalAuthor, "CONFIRMED", true);
        response(own, author, "REJECTED", true);

        long reciprocal = survey(reciprocalAuthor, "OPEN", 10, LATE);
        response(reciprocal, author, "CONFIRMED", true);
        long mostRestricted = survey(author, "OPEN", 10, LATE);
        jdbc.update("UPDATE survey SET min_age = 20, max_age = 30 WHERE id = ?", mostRestricted);
        condition(mostRestricted, "FIELD", "LAW");
        condition(mostRestricted, "FIELD", "DESIGN");
        condition(mostRestricted, "REGION", "SEOUL");
        condition(mostRestricted, "GENDER", "MALE");
        condition(mostRestricted, "GENDER", "FEMALE");
        response(mostRestricted, reciprocalAuthor, "CONFIRMED", true);

        long moreConfirmed = survey(author, "OPEN", 10, EARLY);
        long newer = survey(author, "OPEN", 10, LATE);
        long lowerId = survey(author, "OPEN", 10, EARLY);
        long higherId = survey(author, "OPEN", 10, EARLY);
        for (long surveyId : List.of(moreConfirmed, newer, lowerId, higherId)) {
            condition(surveyId, "GENDER", "FEMALE");
        }
        response(moreConfirmed, reciprocalAuthor, "CONFIRMED", true);

        List<Candidate> ranked = candidates.findRanked(viewer, PROFILE, NOW);
        assertThat(ranked).extracting(candidate -> candidate.survey().getId())
                .containsExactly(reciprocal, mostRestricted, lowerId, higherId, newer, moreConfirmed);
        assertThat(ranked).extracting(Candidate::restrictedItemCount).containsExactly(0, 3, 1, 1, 1, 1);
        assertThat(ranked).extracting(Candidate::answeredMySurvey)
                .containsExactly(true, false, false, false, false, false);
    }

    @Test
    void filtersIneligibleSurveysAndKeepsSurveysWithOnlyTemporarySlotsFull() {
        UUID viewer = member();
        UUID author = member();
        survey(viewer, "OPEN", 1, EARLY);
        survey(author, "CLOSED", 1, EARLY);

        long hidden = survey(author, "OPEN", 1, EARLY);
        hide(viewer, hidden);
        long submitted = survey(author, "OPEN", 2, EARLY);
        response(submitted, viewer, "CONFIRMED", true);
        long legacyConfirmed = survey(author, "OPEN", 2, EARLY);
        response(legacyConfirmed, viewer, "CONFIRMED", false);
        long recalled = survey(author, "OPEN", 1, EARLY);
        response(recalled, viewer, "REJECTED", true);
        long goalReached = survey(author, "OPEN", 1, EARLY);
        response(goalReached, author, "CONFIRMED", true);

        long profileMismatch = survey(author, "OPEN", 1, EARLY);
        condition(profileMismatch, "FIELD", "LAW");
        long ageMismatch = survey(author, "OPEN", 1, EARLY);
        jdbc.update("UPDATE survey SET min_age = 30 WHERE id = ?", ageMismatch);
        long reserved = survey(author, "OPEN", 1, EARLY);
        response(reserved, viewer, "IN_PROGRESS", false);
        hide(author, reserved);

        assertThat(candidates.findRanked(viewer, PROFILE, NOW)).singleElement().satisfies(candidate -> {
            assertThat(candidate.survey().getId()).isEqualTo(reserved);
            assertThat(candidate.recruitment().remaining()).isZero();
        });
    }

    @Test
    void storesRecommendationsByIdAndPreventsDuplicatesWithinTheSameDay() {
        UUID viewer = member();
        UUID author = member();
        long surveyId = survey(author, "OPEN", 1, EARLY);
        long otherSurveyId = survey(author, "OPEN", 1, EARLY);
        LocalDate today = LocalDate.of(2026, 12, 8);
        User user = entityManager.getReference(User.class, viewer);
        Survey survey = entityManager.getReference(Survey.class, surveyId);

        HomeRecommendation first = HomeRecommendation.of(user, today, survey, 11);
        HomeRecommendation nextDay = HomeRecommendation.of(user, today.plusDays(1), survey, 11);
        entityManager.persist(first);
        entityManager.persist(nextDay);
        entityManager.flush();
        entityManager.clear();

        assertThat(first.getId()).isNotNull().isNotEqualTo(nextDay.getId());
        HomeRecommendation saved = entityManager.find(HomeRecommendation.class, first.getId());
        assertThat(saved).isNotNull();
        assertThat(saved.getRecDate()).isEqualTo(today);
        assertThat(saved.getRank()).isEqualTo(11);
        assertThat(saved.getUser().getUserId()).isEqualTo(viewer);
        assertThat(saved.getSurvey().getId()).isEqualTo(surveyId);
        assertThat(entityManager.find(HomeRecommendation.class, nextDay.getId()).getRecDate())
                .isEqualTo(today.plusDays(1));

        assertThat(jdbc.update("""
                INSERT INTO home_recommendation (user_id, rec_date, survey_id, rank)
                VALUES (?, ?, ?, 12)
                ON CONFLICT (user_id, rec_date, survey_id) DO NOTHING
                """, viewer, today, surveyId)).isZero();
        assertThat(jdbc.update("""
                INSERT INTO home_recommendation (user_id, rec_date, survey_id, rank)
                VALUES (?, ?, ?, 11)
                ON CONFLICT (user_id, rec_date, rank) DO NOTHING
                """, viewer, today, otherSurveyId)).isZero();
    }

    private UUID member() {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (user_id, kakao_id, role, status, created_at, updated_at)
                VALUES (?, ?, 'USER', 'PENDING', now(), now())
                """, id, id.toString());
        return id;
    }

    private long survey(UUID author, String status, int targetCount, OffsetDateTime createdAt) {
        return jdbc.queryForObject("""
                INSERT INTO survey (user_id, title, external_url, target_count, duration_minutes,
                                    pay_minutes, status, created_at, updated_at)
                VALUES (?, '추천 설문', 'https://example.com', ?, 5, 5, ?, ?, ?)
                RETURNING id
                """, Long.class, author, targetCount, status, createdAt, createdAt);
    }

    private void condition(long surveyId, String item, String value) {
        jdbc.update("""
                INSERT INTO survey_target_condition (survey_id, item, value, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())
                """, surveyId, item, value);
    }

    private void response(long surveyId, UUID userId, String status, boolean submitted) {
        OffsetDateTime startedAt = OffsetDateTime.parse("2026-12-08T02:58:00Z");
        jdbc.update("""
                INSERT INTO survey_response (survey_id, user_id, status, started_at, expires_at, submitted_at,
                                             created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, now(), now())
                """, surveyId, userId, status, startedAt, startedAt.plusMinutes(10),
                submitted ? startedAt.plusMinutes(1) : null);
    }

    private void hide(UUID userId, long surveyId) {
        entityManager.persist(SurveyHidden.of(entityManager.getReference(User.class, userId),
                entityManager.getReference(Survey.class, surveyId)));
    }
}
