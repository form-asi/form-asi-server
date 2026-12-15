package com.formasiserver.domain.admin.service;

import com.formasiserver.domain.admin.dto.request.AdminReportDecisionRequest;
import com.formasiserver.domain.admin.dto.request.AdminReportFilter;
import com.formasiserver.domain.admin.dto.response.AdminReportDecisionResponse;
import com.formasiserver.domain.admin.dto.response.AdminReportDetailResponse;
import com.formasiserver.domain.admin.dto.response.AdminReportDetailResponse.ImageAccess;
import com.formasiserver.domain.admin.dto.response.AdminReportDetailResponse.Processing;
import com.formasiserver.domain.admin.dto.response.AdminReportListResponse;
import com.formasiserver.domain.admin.dto.response.AdminReportListResponse.Item;
import com.formasiserver.domain.helptime.service.HelpTimeService;
import com.formasiserver.domain.survey.entity.Report;
import com.formasiserver.domain.survey.entity.Report.Status;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyResponse;
import com.formasiserver.domain.survey.infra.SurveyScreenshotStorage;
import com.formasiserver.domain.survey.infra.SurveyScreenshotStorage.SignedRead;
import com.formasiserver.domain.survey.repository.ReportRepository;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Duration IMAGE_READ_TTL = Duration.ofMinutes(5);
    private static final List<Status> COMPLETED_STATUSES = List.of(Status.RECLAIMED, Status.REJECTED);

    private final ReportRepository reportRepository;
    private final SurveyScreenshotStorage screenshotStorage;
    private final HelpTimeService helpTimeService;

    @Transactional(readOnly = true)
    public AdminReportListResponse findReports(AdminReportFilter filter, String keyword, Pageable pageable) {
        List<Status> statuses = switch (filter) {
            case ALL -> List.of(Status.values());
            case PENDING_REVIEW -> List.of(Status.PENDING_REVIEW);
            case COMPLETED -> COMPLETED_STATUSES;
        };
        Slice<Item> reports = reportRepository.findForReview(statuses, keyword.strip(), pageable).map(this::toItem);
        return new AdminReportListResponse(reports.getContent(), reports.hasNext());
    }

    @Transactional(readOnly = true)
    public AdminReportDetailResponse findDetail(long reportId) {
        Report report = reportRepository.findById(reportId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        SurveyResponse response = report.getSurveyResponse();
        List<ImageAccess> evidence = report.getEvidence().stream()
                .map(image -> signImage(image.getObjectKey()))
                .toList();
        String screenshotKey = response.getScreenshotKey();
        ImageAccess responseScreenshot = screenshotKey == null ? null : signImage(screenshotKey);

        return new AdminReportDetailResponse(toItem(report), response.getId(), response.getSubmittedAt(),
                response.getSurvey().getDurationMinutes(), response.getActualDurationSeconds(), report.getReasonOther(),
                report.getDetails(), evidence, responseScreenshot,
                report.getStatus() == Status.PENDING_REVIEW ? response.getPaidMinutes() : null,
                COMPLETED_STATUSES.contains(report.getStatus()) ? toProcessing(report) : null);
    }

    @Transactional
    public AdminReportDecisionResponse decideReport(long reportId, UUID adminId, AdminReportDecisionRequest request) {
        String explanation = request.explanation();
        if (request.decision() == AdminReportDecisionRequest.Decision.REJECT
                && explanation != null && !explanation.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }

        Report report = reportRepository.findForUpdateById(reportId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (report.getStatus() != Status.PENDING_REVIEW) {
            throw new ApiException(ErrorCode.REPORT_ALREADY_PROCESSED);
        }

        if (request.decision() == AdminReportDecisionRequest.Decision.RECLAIM) {
            helpTimeService.reclaimSurveyResponse(report.getSurveyResponse());
            report.reclaim(adminId, Instant.now().truncatedTo(ChronoUnit.MICROS),
                    explanation == null || explanation.isBlank() ? null : explanation.strip());
        } else {
            report.reject(adminId, Instant.now().truncatedTo(ChronoUnit.MICROS));
        }
        return new AdminReportDecisionResponse(reportId, report.getStatus(), toProcessing(report));
    }

    private Item toItem(Report report) {
        SurveyResponse response = report.getSurveyResponse();
        Survey survey = response.getSurvey();
        return new Item(report.getId(), report.getCreatedAt(), report.getStatus(), survey.getId(), survey.getTitle(),
                survey.getUser().getNickname(), response.getUser().getNickname(), report.getReason());
    }

    private Processing toProcessing(Report report) {
        boolean reclaimed = report.getStatus() == Status.RECLAIMED;
        return new Processing(report.getProcessedBy(), report.getProcessedAt(),
                reclaimed ? report.getSurveyResponse().getPaidMinutes() : null, report.getReclaimExplanation(), reclaimed);
    }

    private ImageAccess signImage(String objectKey) {
        SignedRead signed = screenshotStorage.presignView(objectKey, IMAGE_READ_TTL);
        return new ImageAccess(signed.url(), signed.expiresAt());
    }
}
