package com.formasiserver.domain.admin.dto.response;

import com.formasiserver.domain.survey.dto.response.ReceivedSurveyResponsesResponse;
import java.time.Instant;
import java.util.UUID;

public record AdminSeedSurveyResponsesResponse(
        UUID registeredBy,
        Instant registeredAt,
        UUID closedBy,
        Instant closedAt,
        ReceivedSurveyResponsesResponse received
) {
}
