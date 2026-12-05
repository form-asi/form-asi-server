package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record SurveyTargetIncreaseRequest(
        @Schema(description = "기존 목표에 추가할 인원입니다. 1명 이상이어야 합니다.", example = "2")
        @NotNull @Positive Integer additionalCount,
        @Schema(description = "미리보기에서 받은 현재 상태. OPEN 모집 중, GOAL_REACHED 목표 달성, CLOSED 조기 마감",
                example = "CLOSED")
        @NotNull SurveyStatus expectedStatus,
        @Schema(description = "미리보기에서 받은 변경 전 목표 인원", example = "10")
        @NotNull @Positive Integer expectedTargetCount,
        @Schema(description = "미리보기에서 받은 필요 도움 시간(분)", example = "20")
        @NotNull @PositiveOrZero Integer expectedRequiredMinutes
) {
}
