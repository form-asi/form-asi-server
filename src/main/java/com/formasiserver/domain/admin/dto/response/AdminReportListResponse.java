package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.survey.entity.Report.Status;
import com.formasiserver.domain.survey.entity.ReportReason;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AdminReportListResponse(
        List<Item> content,
        boolean hasNext,
        @Schema(description = "검색어를 적용한 탭별 건수. 선택한 탭과 페이지에 관계없이 집계합니다.") Counts counts
) {

    public record Counts(long all, long pendingReview, long completed) {
    }

    @Schema(name = "AdminReportListItem")
    public record Item(
            long reportId,
            Instant reportedAt,
            Status status,
            long surveyId,
            String surveyTitle,
            @Nullable String reporterNickname,
            @Nullable String respondentNickname,
            ReportReason reason
    ) {
    }
}
