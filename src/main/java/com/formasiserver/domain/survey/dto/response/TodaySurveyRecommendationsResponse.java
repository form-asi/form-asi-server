package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

@Schema(description = "오늘의 추천 설문과 도움 시간 진행률")
public record TodaySurveyRecommendationsResponse(
        @Schema(description = "한국 시간 기준 추천 날짜", example = "2026-12-08") LocalDate recDate,
        @Schema(description = "추천 순서대로 선정한 오늘의 목표 설문") List<Card> goalSurveys,
        @Schema(description = "목표에 포함되지 않은 미완료 추천 설문") List<Card> moreSurveys,
        @Schema(description = "목표 설문의 지급 예정 도움 시간 합계(분)", example = "20") int goalMinutes,
        @Schema(description = "오늘 목표 설문에서 받은 도움 시간(분)", example = "15") long goalEarnedMinutes,
        @Schema(description = "오늘 모든 설문에서 받은 도움 시간(분)", example = "25") long todayEarnedMinutes,
        @Schema(description = "현재 도움 시간 잔액(분)", example = "55") long balanceMinutes
) {

    public record Card(
            long surveyId,
            String title,
            @Nullable String targetDescription,
            int durationMinutes,
            int payMinutes,
            @Schema(description = "추가 보상 안내. 값이 있으면 보상 배지를 표시합니다.")
            @Nullable String rewardDescription,
            SurveyStatus status,
            Recruitment recruitment,
            @Schema(description = "등록자가 내 설문에 확정 응답을 남겼는지 여부") boolean answeredMySurvey,
            @Schema(description = "내 응답이 오늘 확정됐는지 여부") boolean completed
    ) {
    }
}
