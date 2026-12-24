package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.survey.entity.SurveyType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AdminHelpTimeTransactionListResponse(List<Item> content, boolean hasNext) {

    @Schema(name = "AdminHelpTimeTransactionItem")
    public record Item(
            @Schema(description = "한국 시간으로 표시한 기준 원장 행의 기록 시각")
            OffsetDateTime createdAt,
            @Schema(description = "원장 이동 종류")
            String type,
            @Schema(description = "화면용 종류 이름. 기획에서 이름을 정하지 않은 경우 null입니다.")
            @Nullable String typeName,
            @Nullable SurveyType surveyType,
            @Nullable String from,
            @Nullable String to,
            long minutes
    ) {
    }
}
