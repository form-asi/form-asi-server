package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record SurveySubmitResponse(
        long responseId,
        @Schema(description = "인증 확정(`CONFIRMED`) 또는 불인정(`REJECTED`)") SurveyResponseStatus status,
        Instant submittedAt,
        @Schema(description = "지급한 도움 시간(분). 불인정이면 0입니다.") int paidMinutes,
        @Schema(description = "현재 도움 시간 잔액(분)") long balanceMinutes,
        @Schema(description = "자리 부족 또는 슬롯 만료로 불인정되면 `SLOT_UNAVAILABLE`, 확정되면 null")
        @Nullable RejectionReason rejectionReason
) {
    public enum RejectionReason {
        SLOT_UNAVAILABLE
    }
}
