package com.formasiserver.domain.survey.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;

public record SurveyScreenshotUploadResponse(
        @Schema(description = "PUT 요청을 보낼 S3 URL") String uploadUrl,
        @Schema(description = "응답 인증 제출에 사용할 파일 키") String objectKey,
        @Schema(description = "PUT 요청에 그대로 포함할 헤더") Map<String, String> headers,
        @Schema(description = "업로드 URL 만료 시각") Instant expiresAt
) {
}
