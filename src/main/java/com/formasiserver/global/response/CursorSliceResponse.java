package com.formasiserver.global.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.jspecify.annotations.Nullable;

@Schema(description = "커서 기반 목록의 한 페이지")
public record CursorSliceResponse<T>(
        @Schema(description = "현재 페이지의 항목 목록") List<T> content,
        PageInfo pageInfo,
        Sort sort
) {

    public record PageInfo(
            @Schema(description = "요청한 페이지 크기", example = "20") int size,
            @Schema(description = "이번 페이지 항목 수", example = "20") int numberOfElements,
            @Schema(description = "다음 페이지 요청의 커서입니다. 마지막 페이지면 null입니다.") @Nullable String nextCursor,
            @Schema(description = "다음 페이지가 있는지 여부", example = "true") boolean hasNext
    ) {
    }

    public record Sort(
            @Schema(description = "정렬 적용 여부", example = "true") boolean sorted,
            @Schema(description = "적용된 정렬 옵션", example = "NEWEST") String sortCriteria,
            @Schema(description = "첫 번째 정렬 키의 방향", example = "DESC") String sortOrder
    ) {
    }
}
