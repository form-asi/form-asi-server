package com.formasiserver.domain.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "API 요청에 사용할 액세스 토큰")
public record AccessTokenResponse(
        @Schema(description = "Authorization 헤더에 Bearer 방식으로 보낼 JWT",
                example = "eyJhbGciOiJIUzI1NiJ9.payload.signature") String accessToken
) {
}
