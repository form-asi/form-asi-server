package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.formasiserver.domain.survey.entity.SurveyType;
import io.swagger.v3.oas.annotations.media.Schema;

public record AdminSeedSurveyCreateResponse(
        long surveyId,
        SurveyType surveyType,
        SurveyStatus status,
        int chargedMinutes,
        @Schema(description = "등록 후 시스템 도움 시간 계정 잔액(분)")
        long systemBalanceAfter
) {
}
