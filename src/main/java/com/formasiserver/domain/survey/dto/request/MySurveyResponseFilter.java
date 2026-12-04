package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.domain.survey.dto.response.MySurveyResponse.Status;

public enum MySurveyResponseFilter {
    ALL,
    IN_PROGRESS,
    ACCEPTED,
    NOT_ACCEPTED;

    public boolean matches(Status status) {
        return switch (this) {
            case ALL -> true;
            case IN_PROGRESS -> status == Status.IN_PROGRESS;
            case ACCEPTED -> status == Status.ACCEPTED;
            case NOT_ACCEPTED -> status == Status.NOT_ACCEPTED;
        };
    }
}
