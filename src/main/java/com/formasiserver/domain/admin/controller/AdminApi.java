package com.formasiserver.domain.admin.controller;

import static com.formasiserver.global.config.SwaggerConfig.BEARER_AUTH;

import com.formasiserver.domain.admin.dto.request.AdminReportDecisionRequest;
import com.formasiserver.domain.admin.dto.request.AdminReportFilter;
import com.formasiserver.domain.admin.dto.response.AdminReportDecisionResponse;
import com.formasiserver.domain.admin.dto.response.AdminReportDetailResponse;
import com.formasiserver.domain.admin.dto.response.AdminReportListResponse;
import com.formasiserver.domain.auth.security.AuthenticatedUser;
import com.formasiserver.global.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Admin", description = "운영진 전용 API")
@SecurityRequirement(name = BEARER_AUTH)
public interface AdminApi {

    @Operation(summary = "어드민 신고 목록 조회", description = """
            신고를 접수순으로 조회합니다. `all=true`이면 검색과 필터를 적용한 모든 행을 반환합니다.
            탭별 건수에는 검색어를 적용하며, 현재 탭과 페이지에 관계없이 반환합니다.
            """)
    @ApiResponse(responseCode = "200", description = "신고 목록 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "필터 또는 페이징 값이 올바르지 않습니다.")
    @ApiResponse(responseCode = "401", description = "유효한 Access 토큰이 필요합니다.")
    @ApiResponse(responseCode = "403", description = "어드민 접근 권한이 없습니다.")
    ResponseEntity<BaseResponse<AdminReportListResponse>> listReports(
            @Parameter(description = "ALL 전체, PENDING_REVIEW 확인 대기, COMPLETED 회수·반려", example = "PENDING_REVIEW")
            AdminReportFilter status,
            @Parameter(description = "신고자·응답자 닉네임 또는 설문 제목에 포함된 검색어") String keyword,
            @Parameter(description = "0부터 시작하는 페이지 번호. 기본값은 0입니다.", example = "0") int page,
            @Parameter(description = "페이지당 행 수. 1~100이며 기본값은 20입니다.", example = "20") int size,
            @Parameter(description = "전체 복사용 플래그. true이면 page와 size를 무시합니다.", example = "false") boolean all);

    @Operation(summary = "어드민 신고 상세 조회", description = """
            신고 사유, 증거 이미지, 응답 인증 이미지와 처리 정보를 조회합니다.
            이미지 조회 URL은 발급 후 5분간 유효합니다.
            """)
    @ApiResponse(responseCode = "200", description = "신고 상세 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "유효한 Access 토큰이 필요합니다.")
    @ApiResponse(responseCode = "403", description = "어드민 접근 권한이 없습니다.")
    @ApiResponse(responseCode = "404", description = "신고를 찾을 수 없습니다.")
    ResponseEntity<BaseResponse<AdminReportDetailResponse>> reportDetail(
            @Parameter(description = "신고 ID", example = "17") long reportId);

    @Operation(summary = "어드민 신고 회수·반려", description = """
            확인 대기 신고를 한 번 처리합니다. 회수하면 지급된 도움 시간을 응답자에게서 차감해 등록자에게 반환합니다.
            반려하면 시간 이동 없이 처리 결과를 기록합니다.
            """)
    @ApiResponse(responseCode = "200", description = "신고 처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "결정 또는 설명이 올바르지 않습니다.")
    @ApiResponse(responseCode = "401", description = "유효한 Access 토큰이 필요합니다.")
    @ApiResponse(responseCode = "403", description = "어드민 접근 권한이 없습니다.")
    @ApiResponse(responseCode = "404", description = "신고를 찾을 수 없습니다.")
    @ApiResponse(responseCode = "409", description = "이미 처리된 신고입니다.")
    ResponseEntity<BaseResponse<AdminReportDecisionResponse>> decideReport(
            @Parameter(hidden = true) AuthenticatedUser principal,
            @Parameter(description = "신고 ID", example = "17") long reportId,
            AdminReportDecisionRequest request);
}
