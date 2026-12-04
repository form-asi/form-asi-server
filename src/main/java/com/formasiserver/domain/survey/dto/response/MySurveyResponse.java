package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveySubmitResponse.RejectionReason;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record MySurveyResponse(
        long surveyId,
        long responseId,
        String title,
        Status status,
        @Nullable Instant submittedAt,
        int paidMinutes,
        @Nullable RejectionReason rejectionReason,
        boolean canCertify
) {

    public enum Status {
        IN_PROGRESS,
        ACCEPTED,
        NOT_ACCEPTED
    }
}
