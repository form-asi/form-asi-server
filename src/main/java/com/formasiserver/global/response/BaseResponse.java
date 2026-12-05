package com.formasiserver.global.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "공통 API 응답")
public record BaseResponse<T>(
        @Schema(description = "요청 처리 성공 여부", example = "true") boolean success,
        @Schema(description = "성공 응답의 데이터입니다. 데이터가 없거나 요청이 실패하면 null입니다.") T data,
        @Schema(description = "실패 응답의 오류 정보입니다. 성공하면 null입니다.") ErrorResponse error
) {

    public static <T> BaseResponse<T> success(T data) {
        return new BaseResponse<>(true, data, null);
    }

    public static BaseResponse<Void> fail(ErrorResponse error) {
        return new BaseResponse<>(false, null, error);
    }

}
