package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public record SurveyDetailResponse(
        long surveyId,
        String title,
        Instant createdAt,
        int durationMinutes,
        int payMinutes,
        @Nullable Integer minAge,
        @Nullable Integer maxAge,
        Map<String, List<String>> targetConditions,
        @Nullable String targetDescription,
        @Nullable String rewardDescription,
        @Nullable String introduction,
        @Schema(description = """
                설문 모집 상태.
                - `OPEN` 설문 모집 중. 진행 중 슬롯까지 합쳐 자리가 다 차면 상태는 `OPEN`이고 `remainingCount`는 0입니다.
                - `GOAL_REACHED` 확정 인원이 목표에 도달했습니다.
                - `CLOSED` 등록자가 조기 마감했습니다.
                """) SurveyStatus status,
        Recruitment recruitment,
        @Schema(description = "현재 사용자 프로필이 설문의 대상 조건과 일치하는지 여부. 시작 버튼 상태는 startAction을 사용합니다.")
        boolean profileMatched,
        @Schema(description = "내 응답 슬롯. 참여 이력이 없으면 null입니다. 확정, 유효한 진행 중 슬롯, 최신 이력 순으로 선택합니다.")
        @Nullable OwnResponse myResponse,
        @Schema(description = "설문 시작하기 버튼 상태.") Action startAction,
        @Schema(description = "응답 인증하기 버튼 상태.") Action certificationAction
) {

    public record Recruitment(
            @Schema(description = "목표 인원.") int targetCount,
            @Schema(description = "인증을 제출해 확정된 인원.") long confirmedCount,
            @Schema(description = "조회 시점에 만료되지 않은 진행 중 슬롯 수.") long inProgressCount,
            @Schema(description = "새로 확보할 수 있는 자리 수. 모집이 종료된 설문에서는 0입니다.") long remainingCount
    ) {
    }

    public record OwnResponse(
            long responseId,
            @Schema(description = """
                    내 응답 슬롯 상태.
                    - `IN_PROGRESS` 자리를 확보했고 슬롯이 아직 유효합니다.
                    - `CONFIRMED` 인증 제출이 확정되었습니다.
                    - `EXPIRED` 슬롯 유효 시간이 지났습니다. 모집 중이면 제출 시 남은 자리에 따라 인정될 수 있습니다.
                    - `REJECTED` 제출한 인증이 불인정되었습니다.
                    """) SurveyResponseStatus status
    ) {
    }

    public record Action(
            @Schema(description = "버튼을 누를 수 있는지 여부.") boolean enabled,
            @Schema(description = """
                    버튼에 표시할 안내 사유. 표시할 사유가 없으면 null입니다.
                    - `OWN_SURVEY` 내가 올린 설문입니다.
                    - `ALREADY_RESPONDED` 이미 응답이 확정된 설문입니다.
                    - `SURVEY_CLOSED` 목표 달성 또는 조기 마감으로 모집이 종료되었습니다.
                    - `PROFILE_MISMATCH` 설문 대상 조건과 프로필이 일치하지 않습니다.
                    - `NO_SLOT_AVAILABLE` 남은 자리가 없습니다.
                    - `START_REQUIRED` 인증 버튼은 활성 상태입니다. 누르면 인증 화면으로 이동하는 대신
                      “설문을 먼저 시작해 주세요”를 표시합니다.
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
        START_REQUIRED
    }
}
