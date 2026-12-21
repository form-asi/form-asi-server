package com.formasiserver.domain.survey.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.formasiserver.domain.auth.jwt.JwtProvider;
import com.formasiserver.domain.auth.repository.AuthTokenRedisRepository;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.infra.SurveyScreenshotStorage;
import com.formasiserver.domain.survey.infra.SurveyScreenshotStorage.SignedRead;
import com.formasiserver.domain.survey.repository.SurveyRepository;
import com.formasiserver.domain.survey.service.SurveyService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class SurveyRegistrationTest {

    private static final String SURVEYS = "/api/v1/surveys";
    private static final String BODY = """
            {"externalUrl":"https://example.com/form","purpose":"OTHER","purposeOther":"업무 개선",
             "method":"OTHER","methodOther":"현장 관찰","title":"업무 도구 조사","targetCount":5,"durationMinutes":10,
             "targetConditions":{"GENDER":["FEMALE"],"OCCUPATION":["EMPLOYEE","FREELANCER","EMPLOYEE"]}}
            """;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private SurveyService surveyService;
    @Autowired
    private SurveyRepository surveyRepository;
    @MockitoBean
    private AuthTokenRedisRepository tokenRepository;
    @MockitoBean
    private SurveyScreenshotStorage screenshotStorage;

    private final List<UUID> createdUsers = new ArrayList<>();
    private final List<Long> createdSeedSurveys = new ArrayList<>();

    @AfterEach
    void removeFixtures() {
        for (long surveyId : createdSeedSurveys) {
            jdbcTemplate.update("""
                    DELETE FROM report WHERE survey_response_id IN (SELECT id FROM survey_response WHERE survey_id = ?)
                    """, surveyId);
            jdbcTemplate.update("""
                    UPDATE time_account issuer SET balance = balance - COALESCE((
                        SELECT sum(t.amount) FROM time_transaction t
                        JOIN time_transfer f ON f.id = t.time_transfer_id
                        WHERE t.time_account_id = issuer.id AND f.survey_id = ?
                    ), 0) WHERE issuer.owner_type = 'BONUS_ISSUER'
                    """, surveyId);
            jdbcTemplate.update("""
                    DELETE FROM time_transaction WHERE time_transfer_id IN (
                        SELECT id FROM time_transfer WHERE survey_id = ?
                    )
                    """, surveyId);
            for (String table : List.of("time_transfer", "time_account", "survey_target_condition", "survey_purpose",
                    "survey_response")) {
                jdbcTemplate.update("DELETE FROM " + table + " WHERE survey_id = ?", surveyId);
            }
            jdbcTemplate.update("DELETE FROM survey WHERE id = ?", surveyId);
        }
        for (UUID userId : createdUsers) {
            jdbcTemplate.update("""
                    DELETE FROM time_transaction WHERE time_transfer_id IN (
                        SELECT t.id FROM time_transfer t JOIN survey s ON s.id = t.survey_id WHERE s.user_id = ?
                    )
                    """, userId);
            for (String table : List.of("time_transfer", "time_account", "survey_target_condition", "survey_purpose")) {
                jdbcTemplate.update("DELETE FROM " + table + " WHERE survey_id IN (SELECT id FROM survey WHERE user_id = ?)",
                        userId);
            }
            jdbcTemplate.update("DELETE FROM survey WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM time_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM user_profile WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", userId);
        }
    }

    @Test
    void registrationRouteDeterminesSurveyOwnershipAndFunding() throws Exception {
        UUID admin = member("ACTIVE", 100);
        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE user_id = ?", admin);
        jdbcTemplate.update("""
                INSERT INTO user_profile (user_id, gender, job, created_at, updated_at)
                VALUES (?, 'FEMALE', 'EMPLOYEE', now(), now())
                """, admin);
        long issuerBefore = issuerBalance();
        UUID issuerId = issuerUserId();
        assertThat(jdbcTemplate.queryForObject("SELECT user_id FROM time_account WHERE owner_type = 'BONUS_ISSUER'",
                UUID.class)).isEqualTo(issuerId);
        long totalBefore = jdbcTemplate.queryForObject("SELECT sum(balance + bonus_balance) FROM time_account", Long.class);
        String access = access(admin);
        var ordinaryJson = objectMapper.readTree(BODY).asObject().put("surveyType", "SIGNUP_BENEFIT");
        long ordinary = surveyId(mvc.perform(register(access, objectMapper.writeValueAsString(ordinaryJson)))
                .andExpect(status().isCreated()).andReturn().getResponse());
        long benefit = registerSeed(access, "SIGNUP_BENEFIT", issuerBefore - 50);
        long circulation = registerSeed(access, "CIRCULATION_SEED", issuerBefore - 100);

        assertSurveyFunding(ordinary, "GENERAL", admin, null, "USER");
        assertSurveyFunding(benefit, "SIGNUP_BENEFIT", issuerId, admin, "BONUS_ISSUER");
        assertSurveyFunding(circulation, "CIRCULATION_SEED", issuerId, admin, "BONUS_ISSUER");
        assertThatThrownBy(() -> jdbcTemplate.update("""
                UPDATE survey SET user_id = ? WHERE id = ?
                """, admin, benefit)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbcTemplate.queryForObject("SELECT balance FROM time_account WHERE user_id = ?", Long.class, admin))
                .isEqualTo(50L);
        assertThat(surveyRepository.findOpenRecommendationSurveys(admin)).extracting(Survey::getId)
                .contains(benefit, circulation).doesNotContain(ordinary);

        mvc.perform(get(SURVEYS + "/{id}", benefit).header(HttpHeaders.AUTHORIZATION, access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startAction.enabled").value(false))
                .andExpect(jsonPath("$.data.startAction.reason").value("SIGNUP_BENEFIT_UNAVAILABLE"));
        mvc.perform(post(SURVEYS + "/{id}/responses/start", benefit).header(HttpHeaders.AUTHORIZATION, access))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SIGNUP_BENEFIT_UNAVAILABLE"));

        mvc.perform(post("/api/v1/admin/seed-surveys/{id}/close", ordinary)
                        .header(HttpHeaders.AUTHORIZATION, access))
                .andExpect(status().isNotFound());
        mvc.perform(post(SURVEYS + "/{id}/close", benefit).header(HttpHeaders.AUTHORIZATION, access))
                .andExpect(status().isNotFound());

        mvc.perform(post(SURVEYS + "/{id}/responses/start", circulation).header(HttpHeaders.AUTHORIZATION, access))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/admin/seed-surveys/{id}/close", circulation)
                        .header(HttpHeaders.AUTHORIZATION, access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.returnedMinutes").value(40))
                .andExpect(jsonPath("$.data.retainedMinutes").value(10));
        assertThat(jdbcTemplate.queryForObject("SELECT closed_by FROM survey WHERE id = ?", UUID.class, circulation))
                .isEqualTo(admin);
        jdbcTemplate.update("""
                UPDATE survey_response SET started_at = now() - interval '2 hours', expires_at = now() - interval '1 hour'
                WHERE survey_id = ?
                """, circulation);
        surveyService.settleExpiredCloseRefunds(circulation);
        surveyService.settleExpiredCloseRefunds(circulation);
        assertThat(issuerBalance()).isEqualTo(issuerBefore - 50);
        assertThat(jdbcTemplate.queryForObject("SELECT balance FROM time_account WHERE survey_id = ?", Long.class,
                circulation)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT sum(balance + bonus_balance) FROM time_account", Long.class))
                .isEqualTo(totalBefore);
    }

    @Test
    void adminsCanInspectAndReclaimSeedResponsesUnderTheirOwnIdentity() throws Exception {
        UUID registrar = member("ACTIVE", null);
        UUID reviewer = member("ACTIVE", null);
        UUID respondent = member("ACTIVE", 0);
        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE user_id IN (?, ?)", registrar, reviewer);
        jdbcTemplate.update("""
                INSERT INTO user_profile (user_id, gender, job, created_at, updated_at)
                VALUES (?, 'FEMALE', 'EMPLOYEE', now(), now())
                """, respondent);
        long initialIssuerBalance = issuerBalance();
        long surveyId = registerSeed(access(registrar), "CIRCULATION_SEED", initialIssuerBalance - 50);
        var opened = mvc.perform(post(SURVEYS + "/{id}/responses/start", surveyId)
                        .header(HttpHeaders.AUTHORIZATION, access(respondent)))
                .andExpect(status().isOk()).andReturn().getResponse();
        long responseId = objectMapper.readTree(opened.getContentAsByteArray()).path("data").path("responseId").asLong();
        String screenshot = "seed-proof";
        Instant expires = Instant.now().plusSeconds(60);
        when(screenshotStorage.presignView(eq(screenshot), any()))
                .thenReturn(new SignedRead("https://example.com/view", expires));
        when(screenshotStorage.presignDownload(eq(screenshot), any(), eq(responseId)))
                .thenReturn(new SignedRead("https://example.com/download", expires));
        mvc.perform(post(SURVEYS + "/{id}/responses/{responseId}/submit", surveyId, responseId)
                        .header(HttpHeaders.AUTHORIZATION, access(respondent)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"objectKey\":\"seed-proof\",\"perceivedDuration\":\"ABOUT_THE_SAME\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        String list = "/api/v1/admin/seed-surveys/{id}/responses";
        mvc.perform(get(list, surveyId).header(HttpHeaders.AUTHORIZATION, access(respondent)))
                .andExpect(status().isForbidden());
        mvc.perform(get(list, surveyId).header(HttpHeaders.AUTHORIZATION, access(issuerUserId())))
                .andExpect(status().isForbidden());
        mvc.perform(get(list, surveyId).header(HttpHeaders.AUTHORIZATION, access(reviewer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.registeredBy").value(registrar.toString()))
                .andExpect(jsonPath("$.data.received.responses[0].responseId").value(responseId));
        mvc.perform(get(list + "/{responseId}/screenshot", surveyId, responseId)
                        .header(HttpHeaders.AUTHORIZATION, access(reviewer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.viewUrl").value("https://example.com/view"));

        String reclaim = list + "/{responseId}/reclaim";
        String reason = "{\"reason\":\"응답 인증 화면 불일치\"}";
        mvc.perform(post(reclaim, surveyId, responseId).header(HttpHeaders.AUTHORIZATION, access(respondent))
                        .contentType(MediaType.APPLICATION_JSON).content(reason))
                .andExpect(status().isForbidden());
        mvc.perform(post(reclaim, surveyId, responseId).header(HttpHeaders.AUTHORIZATION, access(reviewer))
                        .contentType(MediaType.APPLICATION_JSON).content(reason))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("RECLAIMED"))
                .andExpect(jsonPath("$.data.processing.processedBy").value(reviewer.toString()));
        mvc.perform(post(reclaim, surveyId, responseId).header(HttpHeaders.AUTHORIZATION, access(registrar))
                        .contentType(MediaType.APPLICATION_JSON).content(reason))
                .andExpect(status().isConflict());
        assertThat(jdbcTemplate.queryForObject("SELECT processed_by FROM report WHERE survey_response_id = ?",
                UUID.class, responseId)).isEqualTo(reviewer);
        assertThat(jdbcTemplate.queryForObject("SELECT balance FROM time_account WHERE user_id = ?", Long.class,
                respondent)).isZero();
        assertThat(issuerBalance()).isEqualTo(initialIssuerBalance - 40);
    }

    @Test
    void seedRegistrationRequiresAdminAndAnExplicitSeedType() throws Exception {
        UUID user = member("ACTIVE", null);
        UUID admin = member("ACTIVE", null);
        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE user_id = ?", admin);
        String path = "/api/v1/admin/seed-surveys";
        String body = seedBody("SIGNUP_BENEFIT");
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, access(user))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, access(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(seedBody("GENERAL")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, access(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"survey\":" + BODY + "}"))
                .andExpect(status().isBadRequest());
    }

    private long registerSeed(String access, String type, long expectedBalance) throws Exception {
        var result = mvc.perform(post("/api/v1/admin/seed-surveys").header(HttpHeaders.AUTHORIZATION, access)
                .contentType(MediaType.APPLICATION_JSON).content(seedBody(type)))
                .andExpect(status().isCreated());
        long surveyId = surveyId(result.andReturn().getResponse());
        createdSeedSurveys.add(surveyId);
        result.andExpect(jsonPath("$.data.surveyType").value(type))
                .andExpect(jsonPath("$.data.chargedMinutes").value(50))
                .andExpect(jsonPath("$.data.systemBalanceAfter").value(expectedBalance));
        return surveyId;
    }

    private static String seedBody(String type) {
        return "{\"surveyType\":\"" + type + "\",\"survey\":" + BODY + "}";
    }

    private long issuerBalance() {
        return jdbcTemplate.queryForObject("SELECT balance FROM time_account WHERE owner_type = 'BONUS_ISSUER'", Long.class);
    }

    private UUID issuerUserId() {
        return jdbcTemplate.queryForObject("SELECT user_id FROM users WHERE role = 'BONUS_ISSUER'", UUID.class);
    }

    private void assertSurveyFunding(long surveyId, String type, UUID userId, UUID registeredBy, String fundingAccount) {
        assertThat(jdbcTemplate.queryForMap("""
                SELECT survey_type, user_id, registered_by FROM survey WHERE id = ?
                """, surveyId)).containsEntry("survey_type", type).containsEntry("user_id", userId)
                .containsEntry("registered_by", registeredBy);
        assertThat(jdbcTemplate.queryForList("""
                SELECT a.owner_type || ':' || t.amount
                FROM time_transaction t JOIN time_account a ON a.id = t.time_account_id
                JOIN time_transfer f ON f.id = t.time_transfer_id WHERE f.survey_id = ?
                """, String.class, surveyId)).containsExactlyInAnyOrder(fundingAccount + ":-50", "SURVEY:50");
    }

    @Test
    void publishesTheSurveyAndPersistsItsClassificationAndConditions() throws Exception {
        UUID userId = member("ACTIVE", 50);
        MockHttpServletResponse response = mvc.perform(register(access(userId), BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.chargedMinutes").value(50))
                .andExpect(jsonPath("$.data.balanceAfter").value(0))
                .andReturn().getResponse();
        long surveyId = surveyId(response);

        assertThat(jdbcTemplate.queryForMap("""
                SELECT user_id, status, target_count, initial_target_count FROM survey WHERE id = ?
                """, surveyId)).containsEntry("user_id", userId).containsEntry("status", "OPEN")
                .containsEntry("target_count", 5).containsEntry("initial_target_count", 5);
        assertThat(jdbcTemplate.queryForMap("""
                SELECT purpose, purpose_other, method, method_other FROM survey_purpose WHERE survey_id = ?
                """, surveyId)).containsEntry("purpose", "OTHER").containsEntry("purpose_other", "업무 개선")
                .containsEntry("method", "OTHER").containsEntry("method_other", "현장 관찰");
        assertThat(jdbcTemplate.queryForList("""
                SELECT item || ':' || value FROM survey_target_condition WHERE survey_id = ?
                """, String.class, surveyId)).containsExactlyInAnyOrder(
                "GENDER:FEMALE", "OCCUPATION:EMPLOYEE", "OCCUPATION:FREELANCER");
        assertPublished(userId, 1, 0);
    }

    @ParameterizedTest
    @CsvSource(value = {
            "NONE | 50분이 모자라요. 응답 수나 소요 시간을 줄여주세요.",
            "-10 | 도움 시간이 마이너스인 동안은 설문을 올릴 수 없어요.",
            "40 | 10분이 모자라요. 응답 수나 소요 시간을 줄여주세요."
    }, delimiter = '|', nullValues = "NONE")
    void rejectsMissingOrInsufficientBalanceWithoutPublishing(Integer balance, String message) throws Exception {
        UUID userId = member("ACTIVE", balance);
        mvc.perform(register(access(userId), BODY)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("INSUFFICIENT_HELP_TIME"))
                .andExpect(jsonPath("$.error.message").value(message));
        assertPublished(userId, 0, balance);
    }

    @Test
    void requiresAnActiveMemberAndValidInput() throws Exception {
        mvc.perform(post(SURVEYS).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());

        UUID pending = member("PENDING", 60);
        mvc.perform(register(access(pending), BODY)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PROFILE_REQUIRED"));

        UUID active = member("ACTIVE", 60);
        mvc.perform(register(access(active), BODY.replace("https://", "http://")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.errors[0].field").value("externalUrl"))
                .andExpect(jsonPath("$.error.errors[0].message").value("https://로 시작하는 설문 링크를 입력해주세요."));
        assertPublished(pending, 0, 60);
        assertPublished(active, 0, 60);
    }

    @ParameterizedTest
    @CsvSource(value = {
            "13 | 30 | minAge | 만 14세 이상만 이용할 수 있어요.",
            "14 | 101 | maxAge | 100세 이하로 설정해주세요.",
            "35 | 30 | minAge | 최소 나이는 최대 나이보다 클 수 없어요."
    }, delimiter = '|')
    void explainsInvalidTargetAges(int minAge, int maxAge, String field, String message) throws Exception {
        UUID userId = member("ACTIVE", 60);
        var body = objectMapper.readTree(BODY).asObject();
        body.put("minAge", minAge).put("maxAge", maxAge);

        mvc.perform(register(access(userId), objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.errors[0].field").value(field))
                .andExpect(jsonPath("$.error.errors[0].message").value(message));
    }

    @Test
    void chargesOnlyOneOfTwoConcurrentRegistrationsWhenBalanceCoversOne() throws Exception {
        UUID userId = member("ACTIVE", 60);
        String access = access(userId);
        CyclicBarrier start = new CyclicBarrier(2);
        List<MockHttpServletResponse> responses;
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> registerAtBarrier(start, access, BODY));
            var second = executor.submit(() -> registerAtBarrier(start, access, BODY.replace("업무 도구 조사", "다른 설문")));
            responses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        }

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsExactlyInAnyOrder(201, 409);
        MockHttpServletResponse rejected = responses.stream().filter(response -> response.getStatus() == 409)
                .findFirst().orElseThrow();
        assertThat(objectMapper.readTree(rejected.getContentAsByteArray()).path("error").path("code").asString())
                .isEqualTo("INSUFFICIENT_HELP_TIME");
        assertThat(objectMapper.readTree(rejected.getContentAsByteArray()).path("error").path("message").asString())
                .isEqualTo("40분이 모자라요. 응답 수나 소요 시간을 줄여주세요.");
        assertPublished(userId, 1, 10);
    }

    private MockHttpServletResponse registerAtBarrier(CyclicBarrier start, String access, String body) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        return mvc.perform(register(access, body)).andReturn().getResponse();
    }

    private void assertPublished(UUID userId, int published, Integer remaining) {
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM survey WHERE user_id = ?",
                Long.class, userId)).isEqualTo(published);
        for (String table : List.of("time_account", "time_transfer")) {
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM " + table + " WHERE survey_id IN (SELECT id FROM survey WHERE user_id = ?)",
                    Long.class, userId)).isEqualTo(published);
        }
        assertThat(jdbcTemplate.queryForObject("""
                SELECT count(*) FROM time_transaction t JOIN time_transfer f ON f.id = t.time_transfer_id
                JOIN survey s ON s.id = f.survey_id WHERE s.user_id = ?
                """, Long.class, userId)).isEqualTo(2L * published);
        assertThat(jdbcTemplate.queryForList("SELECT balance FROM time_account WHERE user_id = ?", Integer.class, userId))
                .containsExactlyElementsOf(remaining == null ? List.of() : List.of(remaining));
    }

    private UUID member(String status, Integer balance) {
        UUID userId = UUID.randomUUID();
        createdUsers.add(userId);
        jdbcTemplate.update("""
                INSERT INTO users (user_id, kakao_id, birth_date, role, status, created_at, updated_at)
                VALUES (?, ?, DATE '2000-01-01', 'USER', ?, now(), now())
                """, userId, userId.toString(), status);
        if (balance != null) {
            jdbcTemplate.update("""
                    INSERT INTO time_account (user_id, balance, created_at, updated_at) VALUES (?, ?, now(), now())
                    """, userId, balance);
        }
        return userId;
    }

    private String access(UUID userId) {
        return "Bearer " + jwtProvider.issueAccessToken(userId).value();
    }

    private static MockHttpServletRequestBuilder register(String access, String body) {
        return post(SURVEYS).header(HttpHeaders.AUTHORIZATION, access)
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private long surveyId(MockHttpServletResponse response) {
        return objectMapper.readTree(response.getContentAsByteArray()).path("data").path("surveyId").asLong();
    }
}
