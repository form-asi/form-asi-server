package com.formasiserver.domain.user.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "닉네임 사용 가능 여부 확인 결과")
public record NicknameAvailabilityResponse(
        @Schema(description = "요청한 닉네임을 사용할 수 있는지 여부", example = "true") boolean available
) {
}
