package com.formasiserver.domain.helptime.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "현재 도움 시간과 거래 내역")
public record HelpTimeHistoryResponse(
        @Schema(description = "현재 도움 시간 잔액(분). 시간 계정이 없으면 0입니다.", example = "30")
        long helpTimeMinutes,
        @Schema(description = "선택한 필터에 해당하는 최신순 거래 내역. 결과가 없으면 빈 배열입니다.")
        List<HelpTimeTransactionResponse> items
) {
}
