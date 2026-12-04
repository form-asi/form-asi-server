package com.formasiserver.domain.survey.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "응답 인증 이미지 조회·다운로드 주소")
public record SurveyScreenshotAccessResponse(
        @Schema(description = "인증 이미지를 화면에 표시할 GET URL", example = "https://example.com/signed-view")
        String viewUrl,
        @Schema(description = "인증 이미지를 파일로 저장할 GET URL", example = "https://example.com/signed-download")
        String downloadUrl,
        @Schema(description = "두 URL을 함께 사용할 수 있는 만료 시각", example = "2026-12-04T15:17:00Z") Instant expiresAt
) {
}
