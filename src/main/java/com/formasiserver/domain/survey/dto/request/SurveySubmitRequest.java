package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.domain.survey.entity.PerceivedDuration;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SurveySubmitRequest(
        @Schema(description = "업로드 URL 발급 응답으로 받은 파일 키")
        @NotBlank @Size(max = 120) String objectKey,
        @Schema(description = """
                설문에 표시된 시간과 비교해 선택한 값입니다.

                - `MUCH_LONGER` 훨씬 길어요
                - `SLIGHTLY_LONGER` 약간 길어요
                - `ABOUT_THE_SAME` 비슷해요
                - `SLIGHTLY_SHORTER` 약간 짧아요
                - `MUCH_SHORTER` 훨씬 짧아요
                - `UNSURE` 모르겠어요
                """, example = "ABOUT_THE_SAME")
        @NotNull PerceivedDuration perceivedDuration
) {
}
