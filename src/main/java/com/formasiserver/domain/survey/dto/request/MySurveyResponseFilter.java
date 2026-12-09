package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import java.util.EnumSet;
import java.util.Set;

public enum MySurveyResponseFilter {
    ALL,
    IN_PROGRESS,
    ACCEPTED,
    NOT_ACCEPTED;

    public Set<SurveyResponseStatus> candidateStatuses() {
        return switch (this) {
            case ALL -> EnumSet.allOf(SurveyResponseStatus.class);
            case IN_PROGRESS -> Set.of(SurveyResponseStatus.IN_PROGRESS, SurveyResponseStatus.EXPIRED);
            case ACCEPTED -> Set.of(SurveyResponseStatus.CONFIRMED);
            case NOT_ACCEPTED -> Set.of(SurveyResponseStatus.REJECTED);
        };
    }
}
