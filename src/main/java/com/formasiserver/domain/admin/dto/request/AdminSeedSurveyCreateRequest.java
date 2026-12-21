package com.formasiserver.domain.admin.dto.request;

import com.formasiserver.domain.survey.dto.request.SurveyCreateRequest;
import com.formasiserver.domain.survey.entity.SurveyType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record AdminSeedSurveyCreateRequest(
        @NotNull
        @Schema(allowableValues = {"SIGNUP_BENEFIT", "CIRCULATION_SEED"})
        SurveyType surveyType,
        @NotNull @Valid SurveyCreateRequest survey
) {
}
