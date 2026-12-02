package com.formasiserver.domain.survey.service;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Action;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.ActionReason;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.OwnResponse;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyResponse;
import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.formasiserver.domain.survey.repository.SurveyRepository;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository.StatusCount;
import com.formasiserver.domain.survey.repository.SurveyTargetConditionRepository;
import com.formasiserver.domain.survey.utils.SurveyTargetMatcher;
import com.formasiserver.domain.user.dto.response.UserProfileResponse;
import com.formasiserver.domain.user.service.UserService;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SurveyDetailService {

    private final SurveyRepository surveyRepository;
    private final SurveyTargetConditionRepository targetConditionRepository;
    private final SurveyResponseRepository responseRepository;
    private final UserService userService;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SurveyDetailResponse getDetail(UUID userId, long surveyId) {
        UserProfileResponse profile = userService.getMyProfile(userId);
        Survey survey = surveyRepository.findById(surveyId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Map<String, List<String>> conditions = SurveyTargetMatcher.restrictedConditions(
                targetConditionRepository.findAllBySurvey_Id(surveyId));
        boolean matched = SurveyTargetMatcher.matches(survey, conditions, profile);

        Instant now = Instant.now();
        Map<SurveyResponseStatus, Long> counts = responseRepository.countRecruitmentByStatus(surveyId, now).stream()
                .collect(Collectors.toMap(StatusCount::getStatus, StatusCount::getCount));
        long confirmed = counts.getOrDefault(SurveyResponseStatus.CONFIRMED, 0L);
        long inProgress = counts.getOrDefault(SurveyResponseStatus.IN_PROGRESS, 0L);
        SurveyStatus status = survey.getStatus() == SurveyStatus.OPEN && confirmed >= survey.getTargetCount()
                ? SurveyStatus.GOAL_REACHED : survey.getStatus();
        long remaining = status == SurveyStatus.OPEN ? Math.max(0, survey.getTargetCount() - confirmed - inProgress) : 0;
        Recruitment recruitment = new Recruitment(survey.getTargetCount(), confirmed, inProgress, remaining);
        SurveyResponse response = findOwnResponse(surveyId, userId, now).orElse(null);
        OwnResponse ownResponse = response == null ? null : new OwnResponse(response.getId(), response.statusAt(now));
        boolean ownSurvey = survey.getUser().getUserId().equals(userId);
        Action startAction = startAction(ownSurvey, status, matched, remaining, ownResponse);
        Action certificationAction = certificationAction(survey, status, startAction, response, ownResponse);

        return new SurveyDetailResponse(surveyId, survey.getTitle(), survey.getCreatedAt(), survey.getDurationMinutes(),
                survey.getPayMinutes(), survey.getMinAge(), survey.getMaxAge(), conditions, survey.getTargetDescription(),
                survey.getRewardDescription(), survey.getIntroduction(), status, recruitment, matched, ownResponse,
                startAction, certificationAction);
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
        if (response != null && ownResponse != null) {
            if (status == SurveyStatus.OPEN && (ownResponse.status() == SurveyResponseStatus.IN_PROGRESS
                    || ownResponse.status() == SurveyResponseStatus.EXPIRED)) {
                return Action.available();
            }
            if (status == SurveyStatus.CLOSED && ownResponse.status() == SurveyResponseStatus.IN_PROGRESS
                    && survey.getClosedAt() != null && !response.getStartedAt().isAfter(survey.getClosedAt())) {
                return Action.available();
            }
        }
        return startAction.enabled() ? new Action(true, ActionReason.START_REQUIRED) : startAction;
    }
}
