package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record MyRegisteredSurveyResponse(
        long surveyId,
        String title,
        Instant createdAt,
        @Nullable Instant closedAt,
        int durationMinutes,
        SurveyStatus status,
        Recruitment recruitment,
        boolean canClose,
        boolean canIncreaseTarget
) {
}
