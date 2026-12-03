package com.formasiserver.domain.survey.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.formasiserver.domain.auth.jwt.JwtProvider;
import com.formasiserver.domain.auth.repository.AuthTokenRedisRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SurveyDetailTest {

    private static final String DETAIL = "/api/v1/surveys/{surveyId}";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;
    @MockitoBean
    private AuthTokenRedisRepository tokenRepository;

    @Test
    void documentsTheStatusesAndActionReasonsInOpenApi() throws Exception {
        String schemas = "$.components.schemas";
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/surveys/{surveyId}'].get.description",
                        containsString("START_REQUIRED")))
                .andExpect(jsonPath(schemas + ".SurveyDetailResponse.properties.status.description",
                        containsString("GOAL_REACHED")))
                .andExpect(jsonPath(schemas + ".SurveyDetailResponse.properties.profileMismatches.type").value("object"))
                .andExpect(jsonPath(schemas + ".OwnResponse.properties.status.description",
                        containsString("EXPIRED")))
                .andExpect(jsonPath(schemas + ".Action.properties.reason.description",
                        containsString("NO_SLOT_AVAILABLE")));
    }

    @Test
    void readsExistingSurveyAndMatchesAnyValueWithinEachCondition() throws Exception {
        long surveyId = survey(member("ACTIVE", null), 3);
        UUID viewer = member("ACTIVE", null);
        jdbcTemplate.update("INSERT INTO user_profile_fields (user_id, field, created_at, updated_at) "
                + "VALUES (?, 'DESIGN', now(), now()), (?, 'SOFTWARE_DEVELOPMENT', now(), now())", viewer, viewer);
        condition(surveyId, "FIELD", "LAW");
        condition(surveyId, "FIELD", "DESIGN");
        condition(surveyId, "REGION", "SEOUL");
        condition(surveyId, "GENDER", "MALE");
        condition(surveyId, "GENDER", "FEMALE");

        detail(surveyId, viewer).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("업무 도구 조사"))
                .andExpect(jsonPath("$.data.createdAt").isString())
                .andExpect(jsonPath("$.data.durationMinutes").value(5))
                .andExpect(jsonPath("$.data.payMinutes").value(5))
                .andExpect(jsonPath("$.data.targetDescription").value("업무 도구를 사용해 본 분"))
                .andExpect(jsonPath("$.data.externalUrl").doesNotExist())
                .andExpect(jsonPath("$.data.targetConditions.FIELD[0]").value("DESIGN"))
                .andExpect(jsonPath("$.data.targetConditions.GENDER").doesNotExist())
                .andExpect(jsonPath("$.data.recruitment.remainingCount").value(3))
                .andExpect(jsonPath("$.data.profileMatched").value(true))
                .andExpect(jsonPath("$.data.profileMismatches").isMap())
                .andExpect(jsonPath("$.data.profileMismatches").isEmpty())
                .andExpect(jsonPath("$.data.startAction.enabled").value(true))
                .andExpect(jsonPath("$.data.certificationAction.enabled").value(true))
                .andExpect(jsonPath("$.data.certificationAction.reason").value("START_REQUIRED"));

        jdbcTemplate.update("UPDATE user_profile SET region = 'BUSAN' WHERE user_id = ?", viewer);
        detail(surveyId, viewer).andExpect(jsonPath("$.data.profileMatched").value(false))
                .andExpect(jsonPath("$.data.profileMismatches.REGION[0]").value("BUSAN"))
                .andExpect(jsonPath("$.data.profileMismatches.FIELD").doesNotExist())
                .andExpect(jsonPath("$.data.startAction.reason").value("PROFILE_MISMATCH"));

        jdbcTemplate.update("DELETE FROM survey_target_condition WHERE survey_id = ? AND item = 'FIELD' AND value = 'DESIGN'",
                surveyId);
        jdbcTemplate.update("UPDATE survey SET min_age = 100 WHERE id = ?", surveyId);
        String age = Integer.toString(LocalDate.now(ZoneId.of("Asia/Seoul")).getYear() - 2000);
        detail(surveyId, viewer).andExpect(jsonPath("$.data.profileMatched").value(false))
                .andExpect(jsonPath("$.data.profileMismatches.AGE[0]").value(age))
                .andExpect(jsonPath("$.data.profileMismatches.REGION[0]").value("BUSAN"))
                .andExpect(jsonPath("$.data.profileMismatches.FIELD", containsInAnyOrder("DESIGN", "SOFTWARE_DEVELOPMENT")));
    }

    @Test
    void countsOnlyValidSlotsAndRetainsActionsForTheCurrentParticipant() throws Exception {
        long surveyId = survey(member("ACTIVE", null), 2);
        UUID viewer = member("ACTIVE", null);
        UUID other = member("ACTIVE", null);
        slot(surveyId, viewer, "IN_PROGRESS", -1);
        slot(surveyId, other, "CONFIRMED", -1);
        slot(surveyId, other, "IN_PROGRESS", -1);

        detail(surveyId, viewer).andExpect(jsonPath("$.data.recruitment.inProgressCount").value(0))
                .andExpect(jsonPath("$.data.recruitment.remainingCount").value(1))
                .andExpect(jsonPath("$.data.myResponse.status").value("EXPIRED"));

        long current = slot(surveyId, viewer, "IN_PROGRESS", 5);
        detail(surveyId, viewer).andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.recruitment.confirmedCount").value(1))
                .andExpect(jsonPath("$.data.recruitment.inProgressCount").value(1))
                .andExpect(jsonPath("$.data.recruitment.remainingCount").value(0))
                .andExpect(jsonPath("$.data.myResponse.responseId").value(current))
                .andExpect(jsonPath("$.data.startAction.enabled").value(true))
                .andExpect(jsonPath("$.data.certificationAction.enabled").value(true));
        detail(surveyId, member("ACTIVE", null))
                .andExpect(jsonPath("$.data.startAction.reason").value("NO_SLOT_AVAILABLE"));

        jdbcTemplate.update("UPDATE survey_response SET status = 'CONFIRMED' WHERE id = ?", current);
        slot(surveyId, viewer, "IN_PROGRESS", -1);
        detail(surveyId, viewer).andExpect(jsonPath("$.data.status").value("GOAL_REACHED"))
                .andExpect(jsonPath("$.data.myResponse.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.startAction.reason").value("ALREADY_RESPONDED"))
                .andExpect(jsonPath("$.data.certificationAction.reason").value("ALREADY_RESPONDED"));
    }

    @Test
    void allowsCertificationForAValidSlotAcquiredBeforeEarlyClose() throws Exception {
        UUID owner = member("ACTIVE", null);
        long surveyId = survey(owner, 3);
        UUID viewer = member("ACTIVE", "BUSAN");
        condition(surveyId, "REGION", "SEOUL");
        long responseId = slot(surveyId, viewer, "IN_PROGRESS", 5);
        jdbcTemplate.update("UPDATE survey SET status = 'CLOSED', closed_at = now() WHERE id = ?", surveyId);

        detail(surveyId, viewer).andExpect(jsonPath("$.data.profileMatched").value(false))
                .andExpect(jsonPath("$.data.recruitment.remainingCount").value(0))
                .andExpect(jsonPath("$.data.startAction.reason").value("SURVEY_CLOSED"))
                .andExpect(jsonPath("$.data.certificationAction.enabled").value(true));
        detail(surveyId, owner).andExpect(jsonPath("$.data.startAction.reason").value("OWN_SURVEY"));

        jdbcTemplate.update("UPDATE survey_response SET expires_at = now() WHERE id = ?", responseId);
        detail(surveyId, viewer).andExpect(jsonPath("$.data.myResponse.status").value("EXPIRED"))
                .andExpect(jsonPath("$.data.certificationAction.enabled").value(false));
    }

    @Test
    void requiresAuthenticationAndAnActiveProfile() throws Exception {
        mvc.perform(get(DETAIL, 1)).andExpect(status().isUnauthorized());
        detail(1, member("PENDING", null)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PROFILE_REQUIRED"));
        detail(Long.MAX_VALUE, member("ACTIVE", null)).andExpect(status().isNotFound());
    }

    private ResultActions detail(long surveyId, UUID userId) throws Exception {
        entityManager.clear();
        String access = jwtProvider.issueAccessToken(userId).value();
        return mvc.perform(get(DETAIL, surveyId).header(HttpHeaders.AUTHORIZATION, "Bearer " + access));
    }

    private UUID member(String status, String region) {
        UUID userId = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO users (user_id, kakao_id, birth_date, role, status, created_at, updated_at)
                VALUES (?, ?, DATE '2000-01-01', 'USER', ?, now(), now())
                """, userId, userId.toString(), status);
        if (status.equals("ACTIVE")) {
            jdbcTemplate.update("""
                    INSERT INTO user_profile (user_id, gender, job, region, created_at, updated_at)
                    VALUES (?, 'FEMALE', 'EMPLOYEE', ?, now(), now())
                    """, userId, region);
        }
        return userId;
    }

    private long survey(UUID owner, int targetCount) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO survey (user_id, title, external_url, status, target_count, duration_minutes, pay_minutes,
                    target_description, created_at, updated_at)
                VALUES (?, '업무 도구 조사', 'https://example.com/form', 'OPEN', ?, 5, 5, '업무 도구를 사용해 본 분',
                    now(), now()) RETURNING id
                """, Long.class, owner, targetCount);
    }

    private void condition(long surveyId, String item, String value) {
        jdbcTemplate.update("""
                INSERT INTO survey_target_condition (survey_id, item, value, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())
                """, surveyId, item, value);
    }

    private long slot(long surveyId, UUID userId, String status, int expiresInMinutes) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO survey_response (survey_id, user_id, status, started_at, expires_at, created_at, updated_at)
                VALUES (?, ?, ?, now() - interval '10 minutes', now() + make_interval(mins => ?), now(), now())
                RETURNING id
                """, Long.class, surveyId, userId, status, expiresInMinutes);
    }
}
