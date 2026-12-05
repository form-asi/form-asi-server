package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "설문 조기 마감 및 즉시 반환 결과")
public record SurveyCloseResponse(
        @Schema(description = "조기 마감한 설문 ID", example = "17") long surveyId,
        @Schema(description = "조기 마감 상태", example = "CLOSED") SurveyStatus status,
        @Schema(description = "조기 마감 시각", example = "2026-12-05T03:00:00Z") Instant closedAt,
        @Schema(description = "등록자에게 즉시 반환된 도움 시간(분). 만료로 환수한 혜택 시간은 제외합니다.", example = "20")
        int returnedMinutes,
        @Schema(description = "마감 시점에 유효한 응답 슬롯 몫으로 보관한 도움 시간(분)", example = "20")
        int retainedMinutes
) {
}
