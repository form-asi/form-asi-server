package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.admin.dto.response.AdminReportListResponse.Item;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record AdminReportDetailResponse(
        Item report,
        long responseId,
        @Nullable Instant submittedAt,
        int durationMinutes,
        String externalUrl,
        @Nullable Integer minAge,
        @Nullable Integer maxAge,
        @Schema(example = "{\"GENDER\":[\"FEMALE\"],\"REGION\":[\"SEOUL\"]}")
        Map<String, List<String>> targetConditions,
        @Nullable String targetDescription,
        @Nullable String rewardDescription,
        @Nullable Long actualDurationSeconds,
        @Nullable String reasonOther,
        @Nullable String details,
        List<ImageAccess> evidenceImages,
        @Nullable ImageAccess responseScreenshot,
        @Nullable Integer reclaimableMinutes,
        @Nullable Processing processing
) {

    public record ImageAccess(String url, Instant expiresAt) {
    }

    public record Processing(
            @Nullable UUID processedBy,
            @Nullable String processedByNickname,
            @Nullable Instant processedAt,
            @Nullable Integer reclaimedMinutes,
            @Nullable String reclaimExplanation,
            boolean returnedToReporter
    ) {
    }
}
