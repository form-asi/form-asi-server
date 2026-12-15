package com.formasiserver.domain.admin.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record AdminReportDecisionRequest(
        @NotNull Decision decision,
        @Schema(description = "회수 시 응답자에게 보여 줄 선택 설명. 최대 250자입니다.")
        @Nullable @Size(max = 250) String explanation
) {

    public enum Decision {
        RECLAIM,
        REJECT
    }
}
