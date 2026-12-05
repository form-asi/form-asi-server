package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.entity.Report.Status;
import io.swagger.v3.oas.annotations.media.Schema;

public record ReportSubmitResponse(
        @Schema(description = "접수된 신고 ID", example = "17") long reportId,
        @Schema(description = "확인 대기 상태", example = "PENDING_REVIEW") Status status
) {
}
