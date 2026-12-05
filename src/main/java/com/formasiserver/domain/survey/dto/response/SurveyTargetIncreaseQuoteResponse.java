package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "인원 추가 시트에 표시할 도움 시간")
public record SurveyTargetIncreaseQuoteResponse(
        @Schema(description = "설문 ID", example = "17") long surveyId,
        @Schema(description = "변경 후 전체 목표 인원", example = "12") int targetCount,
        @Schema(description = "현재 상태. OPEN 모집 중, GOAL_REACHED 목표 달성, CLOSED 조기 마감", example = "CLOSED")
        SurveyStatus currentStatus,
        @Schema(description = "변경 전 목표 인원", example = "10") int currentTargetCount,
        @Schema(description = "설문 보관 계정에 추가 예치할 도움 시간(분)", example = "20") int requiredMinutes,
        @Schema(description = "만료 슬롯 반환을 반영한 사용 가능 도움 시간(분)", example = "30") long availableMinutes,
        @Schema(description = "부족한 도움 시간(분). 충분하면 0입니다.", example = "0") long shortageMinutes
) {
}
