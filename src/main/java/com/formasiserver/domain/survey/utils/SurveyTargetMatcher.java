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

    public static Map<String, List<String>> findMismatches(Survey survey, Map<String, List<String>> conditions,
            UserProfileResponse profile) {
        Map<String, List<String>> mismatches = new LinkedHashMap<>();
        Integer age = profile.age();
        if (age != null && ((survey.getMinAge() != null && age < survey.getMinAge())
                || (survey.getMaxAge() != null && age > survey.getMaxAge()))) {
            mismatches.put("AGE", List.of(age.toString()));
        }
        for (SurveyTargetItem item : SurveyTargetItem.values()) {
            List<String> selected = conditions.get(item.name());
            if (selected == null) {
                continue;
            }
            List<String> actual = profileValues(item, profile);
            if (!actual.isEmpty() && Collections.disjoint(actual, selected)) {
                mismatches.put(item.name(), actual);
            }
        }
        return Collections.unmodifiableMap(mismatches);
    }

    private static List<String> profileValues(SurveyTargetItem item, UserProfileResponse profile) {
        return switch (item) {
            case GENDER -> codes(profile.gender());
            case OCCUPATION -> codes(profile.occupation());
            case FIELD -> profile.fields().stream().map(ProfileOption::name).toList();
            case REGION -> codes(profile.region());
            case HOUSEHOLD_COMPOSITION -> codes(profile.householdComposition());
            case HOUSEHOLD_SIZE -> codes(profile.householdSize());
            case MARITAL_STATUS -> codes(profile.maritalStatus());
            case CHILDREN_COUNT -> codes(profile.childrenCount());
            case PET_EXPERIENCE -> codes(profile.petExperience());
            case PET_TYPE -> profile.pets().stream().map(ProfileOption::name).toList();
            case DRIVER_LICENSE -> codes(profile.driverLicense());
        };
    }

    private static List<String> codes(@Nullable ProfileOption value) {
        return value == null ? List.of() : List.of(value.name());
    }
}
