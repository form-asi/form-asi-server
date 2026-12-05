package com.formasiserver.domain.survey.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "설문 참여 슬롯과 외부 설문 링크")
public record SurveyStartResponse(
        @Schema(description = "응답 인증에 사용할 슬롯 ID", example = "123") long responseId,
        @Schema(description = "응답할 외부 설문 링크", example = "https://example.com/form") String externalUrl
) {
}
