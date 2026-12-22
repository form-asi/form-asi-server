package com.formasiserver.domain.admin.dto.response;

public record AdminHelpTimeSummaryResponse(long totalMinutes, long systemBalanceMinutes, boolean balanced) {
}
