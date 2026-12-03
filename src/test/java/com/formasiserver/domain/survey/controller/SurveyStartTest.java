package com.formasiserver.domain.survey.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.formasiserver.domain.auth.jwt.JwtProvider;
import com.formasiserver.domain.auth.repository.AuthTokenRedisRepository;
import com.formasiserver.domain.survey.dto.response.SurveyScreenshotUploadResponse;
import com.formasiserver.domain.survey.infra.SurveyScreenshotStorage;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class SurveyStartTest {

    private static final String START = "/api/v1/surveys/{surveyId}/responses/start";
    private static final String UPLOAD = "/api/v1/surveys/{surveyId}/responses/{responseId}/uploads";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @MockitoBean
    private AuthTokenRedisRepository tokenRepository;
    @MockitoBean
    private SurveyScreenshotStorage screenshotStorage;

    private final List<UUID> users = new ArrayList<>();
    private final List<Long> surveys = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (long surveyId : surveys) {
            jdbcTemplate.update("DELETE FROM survey_response WHERE survey_id = ?", surveyId);
            jdbcTemplate.update("DELETE FROM survey_target_condition WHERE survey_id = ?", surveyId);
            jdbcTemplate.update("DELETE FROM survey WHERE id = ?", surveyId);
        }
        for (UUID userId : users) {
            jdbcTemplate.update("DELETE FROM user_profile WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", userId);
        }
    }

    @Test
    void reopensAValidSlotWithoutExtendingItAndCanStartAgainAfterExpiry() throws Exception {
        long surveyId = survey(member("ACTIVE"), 1, 1);
        UUID participant = member("ACTIVE");
        long firstId = responseId(start(surveyId, participant).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.externalUrl").value("https://example.com/form"))
                .andExpect(jsonPath("$.data.expiresAt").doesNotExist()).andReturn());
        OffsetDateTime startedAt = jdbcTemplate.queryForObject(
                "SELECT started_at FROM survey_response WHERE id = ?", OffsetDateTime.class, firstId);
        OffsetDateTime expiresAt = expiresAt(firstId);
        assertThat(expiresAt).isEqualTo(startedAt.plusMinutes(5));

        start(surveyId, participant).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.responseId").value(firstId));
        assertThat(expiresAt(firstId)).isEqualTo(expiresAt);
        assertThat(slotCount(surveyId)).isEqualTo(1);

        jdbcTemplate.update("UPDATE survey_response SET started_at = now() - interval '5 minutes', expires_at = now() "
                + "WHERE id = ?", firstId);
        jdbcTemplate.update("UPDATE survey SET duration_minutes = 6 WHERE id = ?", surveyId);
        long nextId = responseId(start(surveyId, participant).andExpect(status().isOk()).andReturn());
        assertThat(nextId).isNotEqualTo(firstId);
        assertThat(slotCount(surveyId)).isEqualTo(2);
        OffsetDateTime nextStartedAt = jdbcTemplate.queryForObject(
                "SELECT started_at FROM survey_response WHERE id = ?", OffsetDateTime.class, nextId);
        assertThat(expiresAt(nextId)).isEqualTo(nextStartedAt.plusMinutes(12));
    }

    @Test
    void checksAuthenticationAndEligibilityBeforeReturningTheLink() throws Exception {
        UUID owner = member("ACTIVE");
        UUID participant = member("ACTIVE");
        long surveyId = survey(owner, 2, 5);

        mvc.perform(post(START, surveyId)).andExpect(status().isUnauthorized());
        start(surveyId, member("PENDING")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PROFILE_REQUIRED"));
        start(surveyId, owner).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("OWN_SURVEY"));
        start(Long.MAX_VALUE, participant).andExpect(status().isNotFound());

        jdbcTemplate.update("""
                INSERT INTO survey_target_condition (survey_id, item, value, created_at, updated_at)
                VALUES (?, 'REGION', 'BUSAN', now(), now())
                """, surveyId);
        start(surveyId, participant).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PROFILE_MISMATCH"))
                .andExpect(jsonPath("$.data.externalUrl").doesNotExist());
        assertThat(slotCount(surveyId)).isZero();

        jdbcTemplate.update("UPDATE user_profile SET region = 'BUSAN' WHERE user_id = ?", participant);
        start(surveyId, participant).andExpect(status().isOk());
        jdbcTemplate.update("UPDATE survey_response SET status = 'CONFIRMED' WHERE survey_id = ?", surveyId);
        start(surveyId, participant).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ALREADY_RESPONDED"));
        jdbcTemplate.update("UPDATE survey SET target_count = 1 WHERE id = ?", surveyId);
        start(surveyId, member("ACTIVE")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SURVEY_CLOSED"));
        assertThat(slotCount(surveyId)).isEqualTo(1);
    }

    @Test
    void onlyOneParticipantCanAcquireTheLastSlotConcurrently() throws Exception {
        long surveyId = survey(member("ACTIVE"), 1, 5);
        List<MvcResult> results = startTogether(surveyId, member("ACTIVE"), member("ACTIVE"));

        assertThat(results).extracting(result -> result.getResponse().getStatus())
                .containsExactlyInAnyOrder(200, 409);
        MvcResult rejected = results.stream().filter(result -> result.getResponse().getStatus() == 409)
                .findFirst().orElseThrow();
        assertThat(JsonPath.<String>read(rejected.getResponse().getContentAsString(), "$.error.code"))
                .isEqualTo("NO_SLOT_AVAILABLE");
        assertThat(slotCount(surveyId)).isEqualTo(1);
    }

    @Test
    void concurrentRequestsFromTheSameUserReturnTheSameSlot() throws Exception {
        long surveyId = survey(member("ACTIVE"), 2, 5);
        UUID participant = member("ACTIVE");
        List<MvcResult> results = startTogether(surveyId, participant, participant);

        assertThat(results).extracting(result -> result.getResponse().getStatus()).containsExactly(200, 200);
        assertThat(responseId(results.getFirst())).isEqualTo(responseId(results.getLast()));
        assertThat(slotCount(surveyId)).isEqualTo(1);
    }

    @Test
    void issuesScreenshotUploadForAnOwnedSlotEvenAfterItsExpiryWhileTheSurveyIsOpen() throws Exception {
        long surveyId = survey(member("ACTIVE"), 1, 5);
        UUID participant = member("ACTIVE");
        long responseId = responseId(start(surveyId, participant).andExpect(status().isOk()).andReturn());
        jdbcTemplate.update("UPDATE survey_response SET started_at = now() - interval '15 minutes', expires_at = now() "
                + "WHERE id = ?", responseId);
        when(screenshotStorage.presignUpload(surveyId, responseId, "image/png")).thenReturn(
                new SurveyScreenshotUploadResponse("https://example.com/upload", "screenshot-key",
                        Map.of("if-none-match", "*"), Instant.now().plusSeconds(300)));

        upload(surveyId, responseId, participant, "image/png", 10 * 1024 * 1024)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.uploadUrl").value("https://example.com/upload"))
                .andExpect(jsonPath("$.data.objectKey").value("screenshot-key"))
                .andExpect(jsonPath("$.data.headers['if-none-match']").value("*"));
        assertThat(slotCount(surveyId)).isEqualTo(1);
    }

    @Test
    void rejectsUnauthorizedInvalidOrIneligibleScreenshotUploadRequestsBeforeSigning() throws Exception {
        UUID author = member("ACTIVE");
        UUID participant = member("ACTIVE");
        long surveyId = survey(author, 1, 5);
        long otherSurveyId = survey(author, 1, 5);
        long responseId = responseId(start(surveyId, participant).andExpect(status().isOk()).andReturn());

        mvc.perform(post(UPLOAD, surveyId, responseId)).andExpect(status().isUnauthorized());
        upload(surveyId, responseId, author, "image/png", 500).andExpect(status().isNotFound());
        upload(otherSurveyId, responseId, participant, "image/png", 500).andExpect(status().isNotFound());
        upload(surveyId, responseId, participant, "image/gif", 500).andExpect(status().isBadRequest());
        upload(surveyId, responseId, participant, "image/png", 10 * 1024 * 1024 + 1)
                .andExpect(status().isBadRequest());

        jdbcTemplate.update("UPDATE survey_response SET status = 'CONFIRMED' WHERE id = ?", responseId);
        upload(surveyId, responseId, participant, "image/png", 500).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ALREADY_RESPONDED"));
        verifyNoInteractions(screenshotStorage);
    }

    private ResultActions upload(long surveyId, long responseId, UUID userId, String contentType, long sizeBytes)
            throws Exception {
        return mvc.perform(post(UPLOAD, surveyId, responseId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.issueAccessToken(userId).value())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"contentType":"%s", "sizeBytes":%d}
                        """.formatted(contentType, sizeBytes)));
    }

    private List<MvcResult> startTogether(long surveyId, UUID first, UUID second) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var firstRequest = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);
                return start(surveyId, first).andReturn();
            });
            var secondRequest = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);
                return start(surveyId, second).andReturn();
            });
            return List.of(firstRequest.get(10, TimeUnit.SECONDS), secondRequest.get(10, TimeUnit.SECONDS));
        }
    }

    private ResultActions start(long surveyId, UUID userId) throws Exception {
        String access = jwtProvider.issueAccessToken(userId).value();
        return mvc.perform(post(START, surveyId).header(HttpHeaders.AUTHORIZATION, "Bearer " + access));
    }

    private static long responseId(MvcResult result) throws Exception {
        return JsonPath.<Number>read(result.getResponse().getContentAsString(), "$.data.responseId").longValue();
    }

    private OffsetDateTime expiresAt(long responseId) {
        return jdbcTemplate.queryForObject("SELECT expires_at FROM survey_response WHERE id = ?",
                OffsetDateTime.class, responseId);
    }

    private long slotCount(long surveyId) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM survey_response WHERE survey_id = ?",
                Long.class, surveyId);
    }

    private UUID member(String status) {
        UUID userId = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO users (user_id, kakao_id, birth_date, role, status, created_at, updated_at)
                VALUES (?, ?, DATE '2000-01-01', 'USER', ?, now(), now())
                """, userId, userId.toString(), status);
        users.add(userId);
        if (status.equals("ACTIVE")) {
            jdbcTemplate.update("""
                    INSERT INTO user_profile (user_id, gender, job, region, created_at, updated_at)
                    VALUES (?, 'FEMALE', 'EMPLOYEE', 'SEOUL', now(), now())
                    """, userId);
        }
        return userId;
    }

    private long survey(UUID owner, int targetCount, int durationMinutes) {
        long surveyId = jdbcTemplate.queryForObject("""
                INSERT INTO survey (user_id, title, external_url, status, target_count, duration_minutes, pay_minutes,
                    target_description, created_at, updated_at)
                VALUES (?, '업무 도구 조사', 'https://example.com/form', 'OPEN', ?, ?, 5, '업무 도구를 사용해 본 분',
                    now(), now()) RETURNING id
                """, Long.class, owner, targetCount, durationMinutes);
        surveys.add(surveyId);
        return surveyId;
    }
}
