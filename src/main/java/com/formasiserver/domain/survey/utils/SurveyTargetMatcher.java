package com.formasiserver.domain.survey.utils;

import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyTargetCondition;
import com.formasiserver.domain.user.dto.response.UserProfileResponse;
import com.formasiserver.domain.user.entity.profile.ProfileOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

public final class SurveyTargetMatcher {

    private SurveyTargetMatcher() {
    }

    public static Map<String, List<String>> restrictedConditions(List<SurveyTargetCondition> conditions) {
        Map<String, List<String>> selected = conditions.stream().collect(Collectors.groupingBy(
                SurveyTargetCondition::getItem, Collectors.mapping(SurveyTargetCondition::getValue, Collectors.toList())));
        Map<String, List<String>> restricted = new LinkedHashMap<>();
        for (SurveyTargetItem item : SurveyTargetItem.values()) {
            List<String> options = item.restrictedOptions(selected.getOrDefault(item.name(), List.of()));
            if (!options.isEmpty()) {
                restricted.put(item.name(), options);
            }
        }
        return Collections.unmodifiableMap(restricted);
    }

    public static boolean matches(Survey survey, Map<String, List<String>> conditions, UserProfileResponse profile) {
        Integer age = profile.age();
        if (age != null && ((survey.getMinAge() != null && age < survey.getMinAge())
                || (survey.getMaxAge() != null && age > survey.getMaxAge()))) {
            return false;
        }
        for (SurveyTargetItem item : SurveyTargetItem.values()) {
            List<String> selected = conditions.get(item.name());
            if (selected != null && !matchesItem(item, profile, selected)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesItem(SurveyTargetItem item, UserProfileResponse profile, List<String> selected) {
        return switch (item) {
            case GENDER -> matchesValue(profile.gender(), selected);
            case OCCUPATION -> matchesValue(profile.occupation(), selected);
            case FIELD -> matchesAny(profile.fields(), selected);
            case REGION -> matchesValue(profile.region(), selected);
            case HOUSEHOLD_COMPOSITION -> matchesValue(profile.householdComposition(), selected);
            case HOUSEHOLD_SIZE -> matchesValue(profile.householdSize(), selected);
            case MARITAL_STATUS -> matchesValue(profile.maritalStatus(), selected);
            case CHILDREN_COUNT -> matchesValue(profile.childrenCount(), selected);
            case PET_EXPERIENCE -> matchesValue(profile.petExperience(), selected);
            case PET_TYPE -> matchesAny(profile.pets(), selected);
            case DRIVER_LICENSE -> matchesValue(profile.driverLicense(), selected);
        };
    }

    private static boolean matchesValue(@Nullable ProfileOption actual, List<String> selected) {
        return actual == null || selected.contains(actual.name());
    }

    private static boolean matchesAny(List<? extends ProfileOption> actual, List<String> selected) {
        return actual.isEmpty() || actual.stream().anyMatch(value -> selected.contains(value.name()));
    }
}
