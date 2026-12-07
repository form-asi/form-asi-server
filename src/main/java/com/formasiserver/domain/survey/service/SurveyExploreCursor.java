package com.formasiserver.domain.survey.service;

import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;

record SurveyExploreCursor(Instant createdAt, long surveyId) {

    static final String NEWEST = "NEWEST";

    static SurveyExploreCursor decode(String cursor) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", -1);
            if (parts.length != 3 || !NEWEST.equals(parts[0])) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            long surveyId = Long.parseLong(parts[2]);
            if (surveyId <= 0) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            return new SurveyExploreCursor(Instant.parse(parts[1]), surveyId);
        } catch (IllegalArgumentException | DateTimeException e) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }

    String encode() {
        String raw = NEWEST + "|" + createdAt + "|" + surveyId;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
