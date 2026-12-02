package com.formasiserver.domain.survey.utils;

import com.formasiserver.domain.survey.dto.request.SurveyCreateRequest;
import com.formasiserver.domain.survey.entity.SurveyMethod;
import com.formasiserver.domain.survey.entity.SurveyPurposeCode;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.response.ErrorResponse.ValidationError;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

public final class SurveyCreateRequestValidator {

    private static final Set<Integer> DURATIONS = Set.of(1, 2, 3, 5, 7, 10, 15, 20, 30, 40, 50, 60);

    private SurveyCreateRequestValidator() {
    }

    public static void validate(SurveyCreateRequest request) {
        List<ValidationError> errors = new ArrayList<>();
        if (!isHttpsUrl(request.externalUrl())) {
            errors.add(new ValidationError("externalUrl", "https://로 시작하는 설문 링크를 입력해주세요."));
        }

        validateOtherText(errors, "purposeOther", request.purpose() == SurveyPurposeCode.OTHER, request.purposeOther());
        validateOtherText(errors, "methodOther", request.method() == SurveyMethod.OTHER, request.methodOther());

        int duration = request.durationMinutes();
        if (!DURATIONS.contains(duration)) {
            errors.add(new ValidationError("durationMinutes", "목록에서 소요 시간을 선택해주세요."));
        } else if ((long) request.targetCount() * duration > Integer.MAX_VALUE) {
            errors.add(new ValidationError("targetCount", "필요한 도움 시간이 너무 많아요. 응답 수나 소요 시간을 줄여주세요."));
        }

        if (request.minAge() != null && request.maxAge() != null && request.minAge() > request.maxAge()) {
            errors.add(new ValidationError("minAge", "최소 나이는 최대 나이보다 클 수 없어요."));
        }

        if (request.targetConditions() != null) {
            validateConditions(errors, request.targetConditions());
        }

        if (!errors.isEmpty()) {
            throw ApiException.validationFailed(errors);
        }
    }

    private static boolean isHttpsUrl(String link) {
        try {
            URI uri = URI.create(link);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static void validateOtherText(List<ValidationError> errors, String field, boolean otherSelected,
            @Nullable String text) {
        if (otherSelected && (text == null || text.isBlank())) {
            errors.add(new ValidationError(field, "기타를 선택한 경우 내용을 직접 입력해주세요."));
        } else if (!otherSelected && text != null) {
            errors.add(new ValidationError(field, "기타를 선택한 경우에만 입력할 수 있습니다."));
        }
    }

    private static void validateConditions(List<ValidationError> errors, Map<String, Set<String>> conditions) {
        for (var entry : conditions.entrySet()) {
            String item = entry.getKey();
            Set<String> values = entry.getValue();
            if (values == null || !SurveyTargetItem.accepts(item, values)) {
                errors.add(new ValidationError("targetConditions", "대상 조건의 항목에 맞는 선택지를 골라주세요."));
                return;
            }
        }
    }
}
