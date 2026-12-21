package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

@Schema(description = "설문 상세 정보, 모집 현황과 내 참여 상태")
public record SurveyDetailResponse(
        @Schema(description = "설문 ID", example = "17") long surveyId,
        @Schema(description = "설문 제목", example = "대학생 금융 서비스 이용 조사") String title,
        @Schema(description = "설문 등록 시각", example = "2026-12-04T10:00:00Z") Instant createdAt,
        @Schema(description = "설문 소요 시간(분)", example = "10") int durationMinutes,
        @Schema(description = "응답 확정 시 지급할 도움 시간(분)", example = "10") int payMinutes,
        @Schema(description = "최소 만 나이입니다. 제한이 없으면 null입니다.", example = "20")
        @Nullable Integer minAge,
        @Schema(description = "최대 만 나이입니다. 제한이 없으면 null입니다.", example = "29")
        @Nullable Integer maxAge,
        @Schema(description = "프로필 항목별 대상 조건", example = "{\"REGION\":[\"SEOUL\"]}")
        Map<String, List<String>> targetConditions,
        @Schema(description = "등록자가 입력한 구체적인 응답 대상 설명", example = "대학생 중 금융 앱 이용 경험이 있는 분")
        @Nullable String targetDescription,
        @Schema(description = "등록자가 안내한 추가 보상 설명")
        @Nullable String rewardDescription,
        @Schema(description = "등록자가 입력한 설문 소개", example = "대학생의 금융 앱 이용 경험을 알아봅니다.")
        @Nullable String introduction,
        @Schema(description = """
                - `OPEN` 모집 중. 진행 중인 슬롯으로 자리가 잠시 꽉 차도 모집 중으로 표시됩니다.
                - `GOAL_REACHED` 목표 인원 달성
                - `CLOSED` 등록자가 조기 마감
                """, example = "OPEN") SurveyStatus status,
        Recruitment recruitment,
        @Schema(description = "내 프로필이 설문 대상 조건에 맞는지 여부")
        boolean profileMatched,
        @Schema(description = """
                일치하지 않는 조건별 내 프로필 값입니다. 일치하면 빈 객체를 반환합니다.
                항목명과 값은 프로필 코드로 내려가며, `AGE`에는 만 나이가 문자열로 들어갑니다.
                """, example = "{\"AGE\":[\"19\"],\"REGION\":[\"BUSAN\"]}")
        Map<String, List<String>> profileMismatches,
        @Schema(description = "내 응답. 확정된 응답, 유효한 슬롯, 최신 이력 순으로 조회하며 참여 이력이 없으면 null입니다.")
        @Nullable OwnResponse myResponse,
        @Schema(description = "설문 시작하기 버튼 상태") Action startAction,
        @Schema(description = "응답 인증하기 버튼 상태") Action certificationAction
) {

    public record Recruitment(
            @Schema(description = "목표 인원", example = "10") int targetCount,
            @Schema(description = "인증이 확정된 인원", example = "6") long confirmedCount,
            @Schema(description = "유효한 진행 중 슬롯 수", example = "2") long inProgressCount,
            @Schema(description = "남은 자리 수. 모집이 끝나면 0입니다.", example = "2") long remainingCount
    ) {
    }

    public record OwnResponse(
            @Schema(description = "내 응답 슬롯 ID", example = "123") long responseId,
            @Schema(description = """
                    - `IN_PROGRESS` 응답 자리 확보
                    - `CONFIRMED` 인증 확정
                    - `EXPIRED` 슬롯 만료. 모집 중에 빈자리가 있으면 제출 시 인정될 수 있습니다.
                    - `REJECTED` 인증 불인정
                    """) SurveyResponseStatus status
    ) {
    }

    public record Action(
            @Schema(description = "버튼 활성 여부") boolean enabled,
            @Schema(description = """
                    버튼 안내에 사용할 사유입니다. 해당하는 사유가 없으면 null입니다.

                    - `OWN_SURVEY` 내가 올린 설문
                    - `ALREADY_RESPONDED` 인증이 이미 확정된 설문
                    - `SURVEY_CLOSED` 목표 달성 또는 조기 마감
                    - `PROFILE_MISMATCH` 설문 대상 조건과 프로필이 일치하지 않음
                    - `NO_SLOT_AVAILABLE` 남은 자리 없음
                    - `START_REQUIRED` 인증 버튼을 누르면 “설문을 먼저 시작해 주세요” 안내만 표시
                    - `SIGNUP_BENEFIT_ALREADY_GRANTED` 해당 계정의 가입 혜택 지급 이력 있음
                    """) @Nullable ActionReason reason
    ) {

        public static Action available() {
            return new Action(true, null);
        }

        public static Action disabled(ActionReason reason) {
            return new Action(false, reason);
        }
    }

    public enum ActionReason {
        OWN_SURVEY,
        ALREADY_RESPONDED,
        SURVEY_CLOSED,
        PROFILE_MISMATCH,
        NO_SLOT_AVAILABLE,
        START_REQUIRED,
        SIGNUP_BENEFIT_ALREADY_GRANTED
    }
}
