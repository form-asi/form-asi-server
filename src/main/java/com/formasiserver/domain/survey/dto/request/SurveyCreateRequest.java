package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.domain.survey.entity.SurveyMethod;
import com.formasiserver.domain.survey.entity.SurveyPurposeCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.Map;
import java.util.Set;
import org.hibernate.validator.constraints.CodePointLength;
import org.jspecify.annotations.Nullable;

public record SurveyCreateRequest(
        @NotBlank(message = "외부 설문 링크를 입력해주세요.")
        String externalUrl,
        @Schema(description = """
                설문 목적 코드

                - `SCHOOL_ASSIGNMENT` 학교 과제
                - `ACADEMIC_RESEARCH` 학위·학술 연구
                - `CONTEST_ACTIVITY_OR_CAREER` 공모전·대외활동·취업 준비
                - `STARTUP_MARKET_OR_CONSUMER_RESEARCH` 창업·시장·소비자 조사
                - `OTHER` 기타. `purposeOther`에 내용을 입력합니다.
                """, example = "ACADEMIC_RESEARCH")
        @NotNull(message = "설문 목적을 선택해주세요.")
        SurveyPurposeCode purpose,
        @Nullable @CodePointLength(max = 100, message = "기타 설문 목적은 공백 포함 100자 이내로 입력해주세요.")
        String purposeOther,
        @Schema(description = """
                설문 방식 코드

                - `MULTIPLE_CHOICE` 객관식
                - `OPEN_ENDED` 주관식·장문
                - `PARTICIPATORY` 참여형
                - `EXPERIMENT_OR_TASK` 실험·과제 수행형
                - `OTHER` 기타. `methodOther`에 내용을 입력합니다.
                """, example = "MULTIPLE_CHOICE")
        @NotNull(message = "설문 방식을 선택해주세요.")
        SurveyMethod method,
        @Nullable @CodePointLength(max = 100, message = "기타 설문 방식은 공백 포함 100자 이내로 입력해주세요.")
        String methodOther,
        @NotBlank(message = "설문 제목을 입력해주세요.")
        @CodePointLength(max = 100, message = "설문 제목은 공백 포함 100자 이내로 입력해주세요.")
        String title,
        @NotNull(message = "받고 싶은 응답 수를 입력해주세요.")
        @Positive(message = "응답 수는 1명 이상으로 입력해주세요.")
        Integer targetCount,
        @NotNull(message = "소요 시간을 선택해주세요.")
        Integer durationMinutes,
        @Min(value = 14, message = "만 14세 이상만 이용할 수 있어요.")
        @Max(value = 100, message = "100세 이하로 설정해주세요.")
        @Nullable Integer minAge,
        @Min(value = 14, message = "만 14세 이상만 이용할 수 있어요.")
        @Max(value = 100, message = "100세 이하로 설정해주세요.")
        @Nullable Integer maxAge,
        @Schema(description = """
                대상 조건의 항목 코드와 선택지 코드 배열을 보냅니다.
                배열에는 `GET /api/v1/users/profile-options`의 해당 항목에서 받은 `code`를 넣습니다.

                - `GENDER` 성별, `OCCUPATION` 직업, `FIELD` 분야, `REGION` 거주 지역
                - `HOUSEHOLD_COMPOSITION` 가구 구성, `HOUSEHOLD_SIZE` 가구원 수
                - `MARITAL_STATUS` 혼인 상태, `CHILDREN_COUNT` 자녀 수
                - `PET_EXPERIENCE` 반려동물 양육 경험, `PET_TYPE` 반려동물 종류
                - `DRIVER_LICENSE` 운전면허 보유 상태
                """, example = "{\"REGION\":[\"SEOUL\"],\"GENDER\":[\"FEMALE\"]}")
        @Nullable Map<String, Set<String>> targetConditions,
        @Nullable @CodePointLength(max = 200, message = "대상 설명은 공백 포함 200자 이내로 입력해주세요.")
        String targetDescription,
        @Nullable @CodePointLength(max = 700, message = "설문 소개는 공백 포함 700자 이내로 입력해주세요.")
        String introduction,
        @Nullable @CodePointLength(max = 100, message = "보상 설명은 공백 포함 100자 이내로 입력해주세요.")
        String rewardDescription
) {
}
