package com.formasiserver.domain.admin.controller;

import com.formasiserver.domain.admin.dto.request.AdminReportDecisionRequest;
import com.formasiserver.domain.admin.dto.request.AdminReportFilter;
import com.formasiserver.domain.admin.dto.response.AdminReportDecisionResponse;
import com.formasiserver.domain.admin.dto.response.AdminReportDetailResponse;
import com.formasiserver.domain.admin.dto.response.AdminReportListResponse;
import com.formasiserver.domain.admin.service.AdminService;
import com.formasiserver.domain.auth.security.AuthenticatedUser;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import com.formasiserver.global.response.BaseResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin")
public class AdminController implements AdminApi {

    private final AdminService adminService;

    @Override
    @GetMapping("/reports")
    public ResponseEntity<BaseResponse<AdminReportListResponse>> listReports(
            @RequestParam(name = "status", defaultValue = "ALL") AdminReportFilter status,
            @RequestParam(name = "keyword", defaultValue = "") String keyword,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "all", defaultValue = "false") boolean all) {
        if (!all && (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        Pageable pageable = all ? Pageable.unpaged() : PageRequest.of(page, size);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(BaseResponse.success(adminService.findReports(status, keyword, pageable)));
    }

    @Override
    @GetMapping("/reports/{reportId}")
    public ResponseEntity<BaseResponse<AdminReportDetailResponse>> reportDetail(@PathVariable("reportId") long reportId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(BaseResponse.success(adminService.findDetail(reportId)));
    }

    @Override
    @PostMapping("/reports/{reportId}/decision")
    public ResponseEntity<BaseResponse<AdminReportDecisionResponse>> decideReport(
            @AuthenticationPrincipal AuthenticatedUser principal, @PathVariable("reportId") long reportId,
            @Valid @RequestBody AdminReportDecisionRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(BaseResponse.success(adminService.decideReport(reportId, principal.userId(), request)));
    }
}
