package com.formasiserver.domain.helptime.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

@Schema(description = "도움 시간 거래 한 건")
public record HelpTimeTransactionResponse(
        @Schema(description = "거래 기록 시각", example = "2026-12-04T15:12:00Z") Instant createdAt,
        @Schema(description = """
                도움 시간이 변경된 사유 코드입니다. 예를 들어 `SURVEY_REGISTERED`는 설문 등록,
                `SURVEY_RESPONSE_CONFIRMED`는 응답 인증 확정으로 인한 적립입니다.
                """, example = "SURVEY_RESPONSE_CONFIRMED") String reason,
        @Schema(description = "관련 설문 제목입니다. 관련 설문이 없으면 null입니다.", example = "대학생 금융 서비스 이용 조사")
        @Nullable String surveyTitle,
        @Schema(description = "도움 시간 변동량(분). 적립은 양수, 차감은 음수입니다.", example = "5") long changeMinutes,
        @Schema(description = "거래 직후 도움 시간 잔액(분)", example = "30") long balanceAfter,
        @Schema(description = "가입 혜택 시간 만료 시각입니다. 해당하는 만료 시각이 없으면 null입니다.")
        @Nullable Instant expiresAt
) {
}
