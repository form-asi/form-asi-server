package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveySubmitResponse.RejectionReason;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

@Schema(description = "내가 응답한 설문의 목록 항목")
public record MySurveyResponse(
        @Schema(description = "설문 ID", example = "23") long surveyId,
        @Schema(description = "응답 ID", example = "104") long responseId,
        @Schema(description = "설문 제목", example = "모바일 학습 앱 이용 경험") String title,
        @Schema(description = "IN_PROGRESS 진행 중, ACCEPTED 인정, NOT_ACCEPTED 미인정", example = "NOT_ACCEPTED")
        Status status,
        @Schema(description = "인증 제출 시각입니다. 미제출이면 null입니다.", example = "2026-12-04T15:12:00Z")
        @Nullable Instant submittedAt,
        @Schema(description = "이 응답으로 적립된 도움 시간(분)", example = "0") int paidMinutes,
        @Schema(description = "인증을 인정할 수 없는 경우의 사유입니다. 그 외에는 null입니다.",
                example = "SLOT_UNAVAILABLE")
        @Nullable RejectionReason rejectionReason,
        @Schema(description = "조회 시점에 이 응답으로 인증 제출이 가능한지 여부", example = "false")
        boolean canCertify
) {

    public enum Status {
        IN_PROGRESS,
        ACCEPTED,
        NOT_ACCEPTED
    }
}
