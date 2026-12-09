package com.formasiserver.domain.survey.dto.request;

import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;

public record SurveyListCursor(Instant timestamp, long id) {

    public static SurveyListCursor decode(String cursor, String scope) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", -1);
            if (parts.length != 3 || !scope.equals(parts[0])) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            long id = Long.parseLong(parts[2]);
            if (id <= 0) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            return new SurveyListCursor(Instant.parse(parts[1]), id);
        } catch (IllegalArgumentException | DateTimeException e) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }

    public String encode(String scope) {
        String raw = scope + "|" + timestamp + "|" + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
