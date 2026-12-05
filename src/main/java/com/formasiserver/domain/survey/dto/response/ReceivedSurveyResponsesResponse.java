package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import com.formasiserver.domain.survey.entity.PerceivedDuration;
import com.formasiserver.domain.survey.entity.Report.Status;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

@Schema(description = "등록자가 받은 확정 응답과 설문 모집 현황")
public record ReceivedSurveyResponsesResponse(
        @Schema(description = "설문 ID", example = "17") long surveyId,
        @Schema(description = "설문 제목", example = "대학생 금융 서비스 이용 조사") String title,
        @Schema(description = "설문에 표시된 소요 시간(분)", example = "10") int durationMinutes,
        @Schema(description = "`OPEN` 모집 중, `GOAL_REACHED` 목표 달성, `CLOSED` 조기 마감", example = "OPEN")
        SurveyStatus status,
        @Schema(description = "목표·확정·진행 중·남은 인원") Recruitment recruitment,
        @Schema(description = "제출 시각 최신순으로 정렬된 확정 응답") List<ReceivedResponse> responses
) {

    public record ReceivedResponse(
            @Schema(description = "응답 ID", example = "123") long responseId,
            @Schema(description = "응답자 닉네임. 탈퇴한 계정은 ‘탈퇴한 사용자’로 표시합니다.", example = "폼앗이24")
            String nickname,
            @Schema(description = "응답 인증 제출 시각", example = "2026-12-04T15:12:00Z") Instant submittedAt,
            @Schema(description = """
                    설문에 표시된 시간과 비교한 피드백입니다. 기록된 값이 없으면 null입니다.

                    - `MUCH_LONGER` 훨씬 길어요
                    - `SLIGHTLY_LONGER` 약간 길어요
                    - `ABOUT_THE_SAME` 비슷해요
                    - `SLIGHTLY_SHORTER` 약간 짧아요
                    - `MUCH_SHORTER` 훨씬 짧아요
                    - `UNSURE` 모르겠어요
                    """, example = "ABOUT_THE_SAME") @Nullable PerceivedDuration perceivedDuration,
            @Schema(description = "이전에 확인한 최신 응답보다 나중에 제출됐는지 여부", example = "true")
            boolean newResponse,
            @Schema(description = "인증 이미지 미리보기 URL. 이미지가 없거나 보관 기간이 지났으면 null입니다.",
                    example = "https://example.com/signed-view") @Nullable String screenshotUrl,
            @Schema(description = "미리보기 URL의 만료 시각. URL이 없으면 null입니다.", example = "2026-12-04T15:17:00Z")
            @Nullable Instant screenshotUrlExpiresAt,
            @Schema(description = "신고 기록이 없고 제출 후 7일 이내면 true입니다.", example = "true")
            boolean canReport,
            @Schema(description = "신고 ID. 값이 있으면 신고 내역을 열 수 있습니다.", example = "42")
            @Nullable Long reportId,
            @Schema(description = "신고 처리 상태. 값이 없으면 미신고입니다.", example = "PENDING_REVIEW")
            @Nullable Status reportStatus
    ) {
    }
}
