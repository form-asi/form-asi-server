package com.formasiserver.domain.survey.service;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyResponse;
import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository.StatusCount;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

record SurveyRecruitment(SurveyStatus status, long confirmed, long inProgress, long remaining) {

    static SurveyRecruitment from(Survey survey, List<StatusCount> statusCounts) {
        Map<SurveyResponseStatus, Long> counts = statusCounts.stream()
                .collect(Collectors.toMap(StatusCount::getStatus, StatusCount::getCount));
        long confirmed = counts.getOrDefault(SurveyResponseStatus.CONFIRMED, 0L);
        long inProgress = counts.getOrDefault(SurveyResponseStatus.IN_PROGRESS, 0L);
        SurveyStatus status = survey.getStatus() == SurveyStatus.OPEN && confirmed >= survey.getTargetCount()
                ? SurveyStatus.GOAL_REACHED : survey.getStatus();
        long remaining = status == SurveyStatus.OPEN ? Math.max(0, survey.getTargetCount() - confirmed - inProgress) : 0;
        return new SurveyRecruitment(status, confirmed, inProgress, remaining);
    }

    Recruitment toResponse(int targetCount) {
        return new Recruitment(targetCount, confirmed, inProgress, remaining);
    }

    boolean canCertify(SurveyResponse response, SurveyResponseStatus slotStatus) {
        Survey survey = response.getSurvey();
        if (confirmed >= survey.getTargetCount()) {
            return false;
        }
        if (status == SurveyStatus.OPEN) {
            return slotStatus == SurveyResponseStatus.IN_PROGRESS
                    || (slotStatus == SurveyResponseStatus.EXPIRED && remaining > 0);
        }
        return status == SurveyStatus.CLOSED && slotStatus == SurveyResponseStatus.IN_PROGRESS
                && survey.getClosedAt() != null && !response.getStartedAt().isAfter(survey.getClosedAt());
    }
}
