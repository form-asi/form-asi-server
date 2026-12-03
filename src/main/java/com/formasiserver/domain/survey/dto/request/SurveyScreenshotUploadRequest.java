package com.formasiserver.domain.survey.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SurveyScreenshotUploadRequest(
        @Schema(description = "이미지 MIME 타입", allowableValues = {"image/jpeg", "image/png"})
        @NotBlank @Pattern(regexp = "image/(jpeg|png)") String contentType,
        @Schema(description = "파일 크기(바이트)", example = "153600")
        @NotNull @Min(1) @Max(MAX_SIZE_BYTES) Long sizeBytes
) {

    public static final long MAX_SIZE_BYTES = 10 * 1024 * 1024;
}
