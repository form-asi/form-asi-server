package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.admin.dto.response.AdminReportDetailResponse.Processing;
import com.formasiserver.domain.survey.entity.Report.Status;

public record AdminReportDecisionResponse(long reportId, Status status, Processing processing) {
}
