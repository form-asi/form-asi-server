package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.survey.entity.SurveyType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public record AdminSeedSurveyListResponse(List<Item> content, boolean hasNext) {

    @Schema(name = "AdminSeedSurveyListItem")
    public record Item(
            long surveyId,
            SurveyType surveyType,
            @Schema(description = "한국 시간으로 표시한 등록 시각", example = "2026-12-09T11:00:00+09:00")
            OffsetDateTime createdAt,
            String title,
            String externalUrl,
            int durationMinutes,
            Target target,
            int targetCount,
            long confirmedCount,
            long inProgressCount
    ) {
    }

    public record Target(
            @Nullable Integer minAge,
            @Nullable Integer maxAge,
            @Schema(description = "대상을 제한하는 프로필 조건. 조건이 없으면 빈 객체입니다.",
                    example = "{\"GENDER\":[\"FEMALE\"],\"REGION\":[\"SEOUL\"]}")
            Map<String, List<String>> conditions,
            @Nullable String description
    ) {
    }
}
