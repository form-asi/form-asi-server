package com.formasiserver.domain.user.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "저장된 알림 수신 설정")
public record NotificationSettingsResponse(
        @Schema(description = "전체 알림 수신 활성화 여부", example = "true") boolean notificationEnabled
) {
}
