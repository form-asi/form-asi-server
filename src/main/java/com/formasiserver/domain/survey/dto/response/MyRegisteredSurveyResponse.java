package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

@Schema(description = "내가 등록한 설문의 목록 항목")
public record MyRegisteredSurveyResponse(
        @Schema(description = "설문 ID", example = "17") long surveyId,
        @Schema(description = "설문 제목", example = "대학생 금융 서비스 이용 조사") String title,
        Instant createdAt,
        @Schema(description = "목표 달성 또는 조기 마감 시각입니다. 모집 중이면 null입니다.")
        @Nullable Instant closedAt,
        @Schema(description = "설문 소요 시간(분)", example = "10") int durationMinutes,
        @Schema(description = "OPEN 모집 중, GOAL_REACHED 목표 달성, CLOSED 조기 마감", example = "OPEN")
        SurveyStatus status,
        Recruitment recruitment,
        @Schema(description = "조기 마감 동작을 제공할 수 있는 상태인지 여부", example = "true")
        boolean canClose,
        @Schema(description = "인원 추가 동작을 제공할 수 있는 상태인지 여부", example = "true")
        boolean canIncreaseTarget
) {
}
