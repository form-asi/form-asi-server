package com.formasiserver.domain.survey.controller;

import static com.formasiserver.global.config.SwaggerConfig.BEARER_AUTH;

import com.formasiserver.domain.auth.security.AuthenticatedUser;
import com.formasiserver.domain.survey.dto.request.SurveyCreateRequest;
import com.formasiserver.domain.survey.dto.request.SurveyScreenshotUploadRequest;
import com.formasiserver.domain.survey.dto.response.SurveyCreateResponse;
import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse;
import com.formasiserver.domain.survey.dto.response.SurveyScreenshotUploadResponse;
import com.formasiserver.domain.survey.dto.response.SurveyStartResponse;
import com.formasiserver.global.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Survey", description = "설문을 등록하고 관리합니다.")
@SecurityRequirement(name = BEARER_AUTH)
public interface SurveyApi {

    @Operation(summary = "설문 상세 조회", description = """
            설문 정보, 모집 현황, 프로필 매칭과 내 응답 슬롯 상태를 조회합니다.
            버튼의 활성 여부는 `startAction.enabled`와 `certificationAction.enabled`를 사용합니다.
            인증 버튼이 활성 상태여도 `reason`이 `START_REQUIRED`이면 화면을 이동하지 않고
            “설문을 먼저 시작해 주세요”를 표시합니다.
            """)
    @ApiResponse(responseCode = "200", description = "설문 상세 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "유효한 Access 토큰이 필요합니다.")
    @ApiResponse(responseCode = "403", description = "PROFILE_REQUIRED, ACCOUNT_SUSPENDED 또는 ACCOUNT_WITHDRAWN")
    @ApiResponse(responseCode = "404", description = "설문을 찾을 수 없습니다.")
    BaseResponse<SurveyDetailResponse> detail(@Parameter(hidden = true) AuthenticatedUser principal, long surveyId);

    @Operation(summary = "설문 시작하기", description = """
            응답 슬롯을 확보하고 외부 설문 링크를 반환합니다.
            아직 유효한 내 슬롯이 있으면 만료 시간을 연장하지 않고 같은 슬롯과 링크를 반환합니다.
            """)
    @ApiResponse(responseCode = "200", description = "슬롯 예약 또는 재사용 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "유효한 Access 토큰이 필요합니다.")
    @ApiResponse(responseCode = "403", description = "PROFILE_REQUIRED, ACCOUNT_SUSPENDED, ACCOUNT_WITHDRAWN, "
            + "OWN_SURVEY 또는 PROFILE_MISMATCH")
    @ApiResponse(responseCode = "404", description = "설문을 찾을 수 없습니다.")
    @ApiResponse(responseCode = "409", description = "ALREADY_RESPONDED, SURVEY_CLOSED 또는 NO_SLOT_AVAILABLE")
    BaseResponse<SurveyStartResponse> start(@Parameter(hidden = true) AuthenticatedUser principal, long surveyId);

    @Operation(summary = "설문 인증 이미지 업로드 URL 발급", description = """
            인증할 수 있는 내 응답 슬롯에 5분 동안 유효한 S3 업로드 URL을 발급합니다.
            JPG 또는 PNG 한 장을 최대 10MB(10,485,760바이트)까지 업로드할 수 있습니다.
            응답의 `headers`를 그대로 넣고 파일을 요청 본문으로 보내 `uploadUrl`에 PUT 하세요.
            업로드 성공 후 응답 인증 제출에 `objectKey`를 사용하세요.
            """)
    @ApiResponse(responseCode = "200", description = "업로드 URL 발급 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "지원하지 않는 이미지 형식 또는 파일 크기입니다.")
    @ApiResponse(responseCode = "401", description = "유효한 Access 토큰이 필요합니다.")
    @ApiResponse(responseCode = "403", description = "PROFILE_REQUIRED, ACCOUNT_SUSPENDED 또는 ACCOUNT_WITHDRAWN")
    @ApiResponse(responseCode = "404", description = "설문에 속한 본인 응답 슬롯을 찾을 수 없습니다.")
    @ApiResponse(responseCode = "409", description = "ALREADY_RESPONDED 또는 RESPONSE_NOT_CERTIFIABLE")
    @ApiResponse(responseCode = "503", description = "SCREENSHOT_STORAGE_UNAVAILABLE")
    BaseResponse<SurveyScreenshotUploadResponse> createScreenshotUpload(@Parameter(hidden = true) AuthenticatedUser principal,
            long surveyId, long responseId, SurveyScreenshotUploadRequest request);

    @Operation(summary = "설문 공개 등록", description = """
            활성 회원이 설문을 바로 공개합니다. 필요한 도움 시간은 소요 시간과 목표 인원의 곱이며,
            유효한 가입 혜택 시간부터 차감됩니다.

            목적과 방식은 각각 하나씩 선택하고 `OTHER`를 선택한 항목의 직접 입력을 채워주세요.
            """)
    @ApiResponse(responseCode = "201", description = "설문 등록 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "설문 입력값이 올바르지 않습니다.")
    @ApiResponse(responseCode = "401", description = "유효한 Access 토큰이 필요합니다.")
    @ApiResponse(responseCode = "403", description = "PROFILE_REQUIRED, ACCOUNT_SUSPENDED 또는 ACCOUNT_WITHDRAWN")
    @ApiResponse(responseCode = "409", description = "INSUFFICIENT_HELP_TIME. 사용 가능한 도움 시간이 모자라면 부족한 분 수를, "
            + "잔액이 마이너스면 설문을 올릴 수 없다는 안내를 반환합니다.")
    BaseResponse<SurveyCreateResponse> register(@Parameter(hidden = true) AuthenticatedUser principal,
            SurveyCreateRequest request);
}
