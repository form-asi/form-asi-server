package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.domain.survey.entity.ReportReason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record ReportSubmitRequest(
        @Schema(description = """
                신고 사유 코드와 화면 표시 문구

                - `NO_ANSWER` 응답하지 않고 인증만 제출했어요
                - `INCOMPLETE_ANSWER` 설문을 끝까지 하지 않았어요
                - `CARELESS_ANSWER` 불성실하게 답했어요
                - `INELIGIBLE_RESPONDENT` 대상 조건에 맞지 않는데 응답했어요
                - `DUPLICATE_ANSWER` 같은 설문에 중복으로 응답했어요
                - `WRONG_SCREENSHOT` 잘못된 스크린샷을 올렸어요
                - `OTHER` 기타 (직접 입력)
                """, example = "WRONG_SCREENSHOT")
        @NotNull ReportReason reason,
        @Schema(description = "기타(OTHER) 선택 시 필수 직접 입력")
        @Size(max = 250) @Nullable String reasonOther,
        @Schema(description = "선택 상세 설명")
        @Size(max = 250) @Nullable String details,
        @Schema(description = "업로드를 완료한 신고 증거 객체 키 목록")
        @NotEmpty List<@NotBlank @Size(max = 120) String> evidenceKeys
) {
}
