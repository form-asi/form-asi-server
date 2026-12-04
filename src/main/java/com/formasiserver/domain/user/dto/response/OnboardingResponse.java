package com.formasiserver.domain.user.dto.response;

import com.formasiserver.domain.user.entity.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "온보딩 완료 결과")
public record OnboardingResponse(
        @Schema(description = "사용자 ID", example = "e7cc72fc-8b37-44eb-a154-051f5652a9bd") UUID userId,
        @Schema(description = "등록된 닉네임", example = "폼앗이24") String nickname,
        @Schema(description = "온보딩 완료 후 계정 상태", example = "ACTIVE") UserStatus status
) {
}
