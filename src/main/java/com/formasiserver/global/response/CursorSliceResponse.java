package com.formasiserver.global.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.jspecify.annotations.Nullable;

@Schema(description = "커서 기반 목록의 한 페이지")
public record CursorSliceResponse<T>(
        @Schema(description = "현재 페이지의 항목 목록") List<T> items,
        @Schema(description = "다음 페이지가 있는지 여부", example = "true") boolean hasNext,
        @Schema(description = "다음 페이지 요청의 커서입니다. 마지막 페이지면 null입니다.") @Nullable String nextCursor
) {
}
