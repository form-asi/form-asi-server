package com.formasiserver.domain.survey.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;

@Schema(description = "응답 인증 이미지 업로드 정보")
public record SurveyScreenshotUploadResponse(
        @Schema(description = "PUT 요청을 보낼 S3 URL") String uploadUrl,
        @Schema(description = "응답 인증 제출에 사용할 파일 키",
                example = "survey-screenshots/17/123/9fdc9606-1d68-4384-830a-8e94c528857d") String objectKey,
        @Schema(description = "PUT 요청에 그대로 포함할 헤더",
                example = "{\"content-type\":\"image/png\",\"if-none-match\":\"*\"}") Map<String, String> headers,
        @Schema(description = "업로드 URL 만료 시각", example = "2026-12-04T15:05:00Z") Instant expiresAt
) {
}
