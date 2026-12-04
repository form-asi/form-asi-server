package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "설문 등록과 도움 시간 예치 결과")
public record SurveyCreateResponse(
        @Schema(description = "등록된 설문 ID", example = "17") long surveyId,
        @Schema(description = "등록 직후 모집 상태", example = "OPEN") SurveyStatus status,
        @Schema(description = "설문 보관 계정으로 이동한 도움 시간(분)", example = "100") int chargedMinutes,
        @Schema(description = "등록 후 내 도움 시간 잔액(분)", example = "40") long balanceAfter
) {
}
