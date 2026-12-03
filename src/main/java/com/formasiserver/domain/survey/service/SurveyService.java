package com.formasiserver.domain.survey.service;

import com.formasiserver.domain.helptime.service.HelpTimeService;
import com.formasiserver.domain.survey.dto.request.SurveyCreateRequest;
import com.formasiserver.domain.survey.dto.request.SurveySubmitRequest;
import com.formasiserver.domain.survey.dto.response.SurveyCreateResponse;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Action;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.ActionReason;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.OwnResponse;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse;
import com.formasiserver.domain.survey.dto.response.SurveyScreenshotUploadResponse;
import com.formasiserver.domain.survey.dto.response.SurveyStartResponse;
import com.formasiserver.domain.survey.dto.response.SurveySubmitResponse;
import com.formasiserver.domain.survey.dto.response.SurveySubmitResponse.RejectionReason;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyPurpose;
import com.formasiserver.domain.survey.entity.SurveyResponse;
import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.formasiserver.domain.survey.entity.SurveyTargetCondition;
import com.formasiserver.domain.survey.infra.SurveyScreenshotStorage;
import com.formasiserver.domain.survey.repository.SurveyPurposeRepository;
import com.formasiserver.domain.survey.repository.SurveyRepository;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository;
import com.formasiserver.domain.survey.repository.SurveyTargetConditionRepository;
import com.formasiserver.domain.survey.utils.SurveyCreateRequestValidator;
import com.formasiserver.domain.survey.utils.SurveyTargetMatcher;
import com.formasiserver.domain.user.dto.response.UserProfileResponse;
import com.formasiserver.domain.user.entity.User;
import com.formasiserver.domain.user.repository.UserRepository;
import com.formasiserver.domain.user.service.UserService;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SurveyService {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");
    private static final int DAILY_HELP_TIME_LIMIT = 200;

    private final SurveyRepository surveyRepository;
    private final SurveyPurposeRepository surveyPurposeRepository;
    private final SurveyTargetConditionRepository targetConditionRepository;
    private final SurveyResponseRepository responseRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final HelpTimeService helpTimeService;
    private final SurveyScreenshotStorage screenshotStorage;

    @Transactional
    public SurveyCreateResponse register(UUID userId, SurveyCreateRequest request) {
        User user = requireActiveUser(userId);
        SurveyCreateRequestValidator.validate(request);

        Survey survey = surveyRepository.save(Survey.builder()
                .user(user)
                .title(request.title())
                .externalUrl(request.externalUrl())
                .targetCount(request.targetCount())
                .durationMinutes(request.durationMinutes())
                .targetDescription(request.targetDescription())
                .rewardDescription(request.rewardDescription())
                .introduction(request.introduction())
                .minAge(request.minAge())
                .maxAge(request.maxAge())
                .build());
        surveyPurposeRepository.save(SurveyPurpose.of(survey, request.purpose(), request.purposeOther(),
                request.method(), request.methodOther()));
        if (request.targetConditions() != null) {
            targetConditionRepository.saveAll(request.targetConditions().entrySet().stream()
                    .flatMap(entry -> entry.getValue().stream()
                            .map(value -> SurveyTargetCondition.of(survey, entry.getKey(), value)))
                    .toList());
        }

        int chargedMinutes = Math.multiplyExact(survey.getDurationMinutes(), survey.getTargetCount());
        long balanceAfter = helpTimeService.reserveForSurveyRegistration(survey);
        return new SurveyCreateResponse(survey.getId(), survey.getStatus(), chargedMinutes, balanceAfter);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SurveyDetailResponse getDetail(UUID userId, long surveyId) {
        UserProfileResponse profile = userService.getMyProfile(userId);
        Survey survey = surveyRepository.findById(surveyId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Map<String, List<String>> conditions = SurveyTargetMatcher.restrictedConditions(
                targetConditionRepository.findAllBySurvey_Id(surveyId));
        Map<String, List<String>> profileMismatches = SurveyTargetMatcher.findMismatches(survey, conditions, profile);
        boolean matched = profileMismatches.isEmpty();

        Instant now = Instant.now();
        SurveyRecruitment seats = SurveyRecruitment.from(survey, responseRepository.countRecruitmentByStatus(surveyId, now));
        Recruitment recruitment = new Recruitment(survey.getTargetCount(), seats.confirmed(), seats.inProgress(),
                seats.remaining());
        SurveyResponse response = findOwnResponse(surveyId, userId, now).orElse(null);
        OwnResponse ownResponse = response == null ? null : new OwnResponse(response.getId(), response.statusAt(now));
        boolean ownSurvey = survey.getUser().getUserId().equals(userId);
        Action startAction = startAction(ownSurvey, seats.status(), matched, seats.remaining(), ownResponse);
        Action certificationAction = certificationAction(survey, seats.status(), startAction, response, ownResponse);

        return new SurveyDetailResponse(surveyId, survey.getTitle(), survey.getCreatedAt(), survey.getDurationMinutes(),
                survey.getPayMinutes(), survey.getMinAge(), survey.getMaxAge(), conditions, survey.getTargetDescription(),
                survey.getRewardDescription(), survey.getIntroduction(), seats.status(), recruitment, matched,
                profileMismatches, ownResponse, startAction, certificationAction);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SurveyStartResponse start(UUID userId, long surveyId) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED));
        UserProfileResponse profile = userService.getMyProfile(userId);
        Survey survey = surveyRepository.findForUpdateById(surveyId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (survey.getUser().getUserId().equals(userId)) {
            throw new ApiException(ErrorCode.OWN_SURVEY);
        }
        if (responseRepository.findFirstBySurvey_IdAndUser_UserIdAndStatusOrderByIdDesc(
                surveyId, userId, SurveyResponseStatus.CONFIRMED).isPresent()) {
            throw new ApiException(ErrorCode.ALREADY_RESPONDED);
        }

        Map<String, List<String>> conditions = SurveyTargetMatcher.restrictedConditions(
                targetConditionRepository.findAllBySurvey_Id(surveyId));
        Instant now = Instant.now();
        SurveyRecruitment seats = SurveyRecruitment.from(survey,
                responseRepository.countRecruitmentByStatus(surveyId, now));
        if (seats.status() != SurveyStatus.OPEN) {
            throw new ApiException(ErrorCode.SURVEY_CLOSED);
        }
        if (!SurveyTargetMatcher.findMismatches(survey, conditions, profile).isEmpty()) {
            throw new ApiException(ErrorCode.PROFILE_MISMATCH);
        }

        Optional<SurveyResponse> existing =
                responseRepository.findFirstBySurvey_IdAndUser_UserIdAndStatusAndExpiresAtAfterOrderByIdDesc(
                        surveyId, userId, SurveyResponseStatus.IN_PROGRESS, now);
        if (existing.isPresent()) {
            return new SurveyStartResponse(existing.get().getId(), survey.getExternalUrl());
        }
        if (seats.remaining() == 0) {
            throw new ApiException(ErrorCode.NO_SLOT_AVAILABLE);
        }
        LocalDate today = now.atZone(KOREA_ZONE).toLocalDate();
        long minutes = responseRepository.sumEarnedAndInProgressMinutes(userId, today.atStartOfDay(KOREA_ZONE).toInstant(),
                today.plusDays(1).atStartOfDay(KOREA_ZONE).toInstant(), now);
        if (minutes >= DAILY_HELP_TIME_LIMIT) {
            throw new ApiException(ErrorCode.DAILY_HELP_TIME_LIMIT_REACHED);
        }

        SurveyResponse response = responseRepository.save(SurveyResponse.start(survey, user, now));
        return new SurveyStartResponse(response.getId(), survey.getExternalUrl());
    }

    @Transactional(readOnly = true)
    public SurveyScreenshotUploadResponse createScreenshotUpload(UUID userId, long surveyId, long responseId,
            String contentType) {
        requireActiveUser(userId);
        SurveyResponse response = responseRepository.findByIdAndSurvey_IdAndUser_UserId(responseId, surveyId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (responseRepository.findFirstBySurvey_IdAndUser_UserIdAndStatusOrderByIdDesc(
                surveyId, userId, SurveyResponseStatus.CONFIRMED).isPresent()) {
            throw new ApiException(ErrorCode.ALREADY_RESPONDED);
        }

        if (response.getStatus() == SurveyResponseStatus.REJECTED) {
            throw new ApiException(ErrorCode.RESPONSE_NOT_CERTIFIABLE);
        }
        return screenshotStorage.presignUpload(surveyId, responseId, contentType);
    }

    @Transactional
    public SurveySubmitResponse submit(UUID userId, long surveyId, long responseId, SurveySubmitRequest request) {
        validateActiveUser(userRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED)));
        Survey survey = surveyRepository.findForUpdateById(surveyId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        SurveyResponse response = responseRepository.findByIdAndSurvey_IdAndUser_UserId(responseId, surveyId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (response.getSubmittedAt() != null) {
            return submissionResult(response, helpTimeService.getBalanceMinutes(userId));
        }
        if (responseRepository.findFirstBySurvey_IdAndUser_UserIdAndStatusOrderByIdDesc(
                surveyId, userId, SurveyResponseStatus.CONFIRMED).isPresent()) {
            throw new ApiException(ErrorCode.ALREADY_RESPONDED);
        }

        screenshotStorage.validateUploadedObject(surveyId, responseId, request.objectKey());
        Instant now = Instant.now();
        SurveyRecruitment seats = SurveyRecruitment.from(survey,
                responseRepository.countRecruitmentByStatus(surveyId, now));
        SurveyResponseStatus slotStatus = response.statusAt(now);
        boolean accepted = seats.confirmed() < survey.getTargetCount()
                && canCertify(survey, seats.status(), response, slotStatus)
                && (slotStatus != SurveyResponseStatus.EXPIRED || seats.remaining() > 0);
        if (!accepted) {
            response.finish(now, request.objectKey(), request.perceivedDuration(), false);
            return submissionResult(response, helpTimeService.getBalanceMinutes(userId));
        }

        if (slotStatus == SurveyResponseStatus.EXPIRED) {
            responseRepository.findFirstBySurvey_IdAndUser_UserIdAndStatusAndExpiresAtAfterOrderByIdDesc(
                    surveyId, userId, SurveyResponseStatus.IN_PROGRESS, now).ifPresent(SurveyResponse::release);
        }
        response.finish(now, request.objectKey(), request.perceivedDuration(), true);
        long balance = helpTimeService.payForSurveyResponse(response);
        if (seats.status() == SurveyStatus.OPEN && seats.confirmed() + 1 == survey.getTargetCount()) {
            survey.reachGoal(now);
        }
        return submissionResult(response, balance);
    }

    private static SurveySubmitResponse submissionResult(SurveyResponse response, long balance) {
        RejectionReason rejectionReason = response.getStatus() == SurveyResponseStatus.REJECTED
                ? RejectionReason.SLOT_UNAVAILABLE : null;
        return new SurveySubmitResponse(response.getId(), response.getStatus(), response.getSubmittedAt(),
                response.getPaidMinutes(), balance, rejectionReason);
    }

    private User requireActiveUser(UUID userId) {
        return validateActiveUser(userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED)));
    }

    private static User validateActiveUser(User user) {
        return switch (user.getStatus()) {
            case PENDING -> throw new ApiException(ErrorCode.PROFILE_REQUIRED);
            case SUSPENDED -> throw new ApiException(ErrorCode.ACCOUNT_SUSPENDED);
            case WITHDRAWN -> throw new ApiException(ErrorCode.ACCOUNT_WITHDRAWN);
            case ACTIVE -> user;
        };
    }

    private Optional<SurveyResponse> findOwnResponse(long surveyId, UUID userId, Instant now) {
        return responseRepository.findFirstBySurvey_IdAndUser_UserIdAndStatusOrderByIdDesc(
                        surveyId, userId, SurveyResponseStatus.CONFIRMED)
                .or(() -> responseRepository.findFirstBySurvey_IdAndUser_UserIdAndStatusAndExpiresAtAfterOrderByIdDesc(
                        surveyId, userId, SurveyResponseStatus.IN_PROGRESS, now))
                .or(() -> responseRepository.findFirstBySurvey_IdAndUser_UserIdOrderByIdDesc(surveyId, userId));
    }

    private static Action startAction(boolean ownSurvey, SurveyStatus status, boolean matched, long remaining,
            @Nullable OwnResponse response) {
        if (ownSurvey) {
            return Action.disabled(ActionReason.OWN_SURVEY);
        }
        if (response != null && response.status() == SurveyResponseStatus.CONFIRMED) {
            return Action.disabled(ActionReason.ALREADY_RESPONDED);
        }
        if (status != SurveyStatus.OPEN) {
            return Action.disabled(ActionReason.SURVEY_CLOSED);
        }
        if (!matched) {
            return Action.disabled(ActionReason.PROFILE_MISMATCH);
        }
        if (remaining == 0 && (response == null || response.status() != SurveyResponseStatus.IN_PROGRESS)) {
            return Action.disabled(ActionReason.NO_SLOT_AVAILABLE);
        }
        return Action.available();
    }

    private static Action certificationAction(Survey survey, SurveyStatus status, Action startAction,
            @Nullable SurveyResponse response, @Nullable OwnResponse ownResponse) {
        if (startAction.reason() == ActionReason.OWN_SURVEY || startAction.reason() == ActionReason.ALREADY_RESPONDED) {
            return startAction;
        }
        if (response != null && ownResponse != null && canCertify(survey, status, response, ownResponse.status())) {
            return Action.available();
        }
        return startAction.enabled() ? new Action(true, ActionReason.START_REQUIRED) : startAction;
    }

    private static boolean canCertify(Survey survey, SurveyStatus surveyStatus, SurveyResponse response,
            SurveyResponseStatus slotStatus) {
        if (surveyStatus == SurveyStatus.OPEN) {
            return slotStatus == SurveyResponseStatus.IN_PROGRESS || slotStatus == SurveyResponseStatus.EXPIRED;
        }
        return surveyStatus == SurveyStatus.CLOSED && slotStatus == SurveyResponseStatus.IN_PROGRESS
                && survey.getClosedAt() != null && !response.getStartedAt().isAfter(survey.getClosedAt());
    }
}
