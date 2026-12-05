package com.formasiserver.global.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "API 요청 실패 정보")
public record ErrorResponse(
        @Schema(description = "오류 코드", example = "VALIDATION_FAILED") String code,
        @Schema(description = "오류 안내 메시지", example = "입력값을 확인해주세요.") String message,
        @Schema(description = "필드별 검증 오류입니다. 해당 사항이 없으면 빈 배열입니다.") List<ValidationError> errors
) {

    public ErrorResponse {
        errors = List.copyOf(errors);
    }

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, List.of());
    }

    public static ErrorResponse of(String code, String message, List<ValidationError> errors) {
        return new ErrorResponse(code, message, errors);
    }

    public record ValidationError(
            @Schema(description = "검증에 실패한 요청 필드", example = "nickname") String field,
            @Schema(description = "필드별 오류 안내", example = "닉네임을 입력해주세요.") String message
    ) {
    }

}
