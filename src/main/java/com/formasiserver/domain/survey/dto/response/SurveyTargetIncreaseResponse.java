package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "목표 인원 추가 및 재오픈 결과")
public record SurveyTargetIncreaseResponse(
        @Schema(description = "설문 ID", example = "17") long surveyId,
        @Schema(description = "인원 추가 후 모집 상태", example = "OPEN") SurveyStatus status,
        @Schema(description = "변경 후 목표와 확정·진행 중·남은 인원") Recruitment recruitment,
        @Schema(description = "보관 계정에 추가 예치한 도움 시간(분)", example = "20") int chargedMinutes,
        @Schema(description = "인원 추가 후 내 도움 시간 잔액(분)", example = "10") long balanceAfter
) {
}
