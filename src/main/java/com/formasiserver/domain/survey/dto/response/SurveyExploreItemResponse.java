package com.formasiserver.domain.survey.dto.response;

import com.formasiserver.domain.survey.dto.response.SurveyDetailResponse.Recruitment;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

@Schema(description = "전체 설문 목록에 표시하는 설문 카드")
public record SurveyExploreItemResponse(
        long surveyId,
        String title,
        int durationMinutes,
        int payMinutes,
        @Nullable Integer minAge,
        @Nullable Integer maxAge,
        @Schema(example = "{\"GENDER\":[\"FEMALE\"],\"REGION\":[\"SEOUL\"]}")
        Map<String, List<String>> targetConditions,
        @Nullable String targetDescription,
        Recruitment recruitment,
        boolean hasReward,
        @Schema(description = "설문 등록자가 내 설문에 확정 응답을 남긴 이력이 있는지 여부")
        boolean answeredMySurvey
) {
}
