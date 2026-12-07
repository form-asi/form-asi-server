package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;

public record SurveyExploreCursor(Instant createdAt, long surveyId, int durationMinutes) {

    public static SurveyExploreCursor decode(String cursor, SurveyExploreSort sort) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", -1);
            boolean durationSort = sort.isDurationSort();
            if (parts.length != (durationSort ? 4 : 3) || !sort.name().equals(parts[0])) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            long surveyId = Long.parseLong(parts[2]);
            int durationMinutes = durationSort ? Integer.parseInt(parts[3]) : 0;
            if (surveyId <= 0 || (durationSort && durationMinutes <= 0)) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            return new SurveyExploreCursor(Instant.parse(parts[1]), surveyId, durationMinutes);
        } catch (IllegalArgumentException | DateTimeException e) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }

    public String encode(SurveyExploreSort sort) {
        String raw = sort.name() + "|" + createdAt + "|" + surveyId;
        if (sort.isDurationSort()) {
            raw += "|" + durationMinutes;
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
