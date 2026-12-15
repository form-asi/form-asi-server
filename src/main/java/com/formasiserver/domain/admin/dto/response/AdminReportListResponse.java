package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.survey.entity.Report.Status;
import com.formasiserver.domain.survey.entity.ReportReason;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AdminReportListResponse(List<Item> content, boolean hasNext) {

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
