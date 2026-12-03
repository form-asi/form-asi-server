package com.formasiserver.domain.survey.utils;

import com.formasiserver.domain.user.entity.profile.ChildrenCount;
import com.formasiserver.domain.user.entity.profile.DriverLicense;
import com.formasiserver.domain.user.entity.profile.Field;
import com.formasiserver.domain.user.entity.profile.Gender;
import com.formasiserver.domain.user.entity.profile.HouseholdComposition;
import com.formasiserver.domain.user.entity.profile.HouseholdSize;
import com.formasiserver.domain.user.entity.profile.MaritalStatus;
import com.formasiserver.domain.user.entity.profile.Occupation;
import com.formasiserver.domain.user.entity.profile.PetExperience;
import com.formasiserver.domain.user.entity.profile.PetType;
import com.formasiserver.domain.user.entity.profile.ProfileOption;
import com.formasiserver.domain.user.entity.profile.Region;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

enum SurveyTargetItem {
    GENDER(Gender.values()),
    OCCUPATION(Occupation.values()),
    FIELD(Field.values()),
    REGION(Region.values()),
    HOUSEHOLD_COMPOSITION(HouseholdComposition.values()),
    HOUSEHOLD_SIZE(HouseholdSize.values()),
    MARITAL_STATUS(MaritalStatus.values()),
    CHILDREN_COUNT(ChildrenCount.values()),
    PET_EXPERIENCE(PetExperience.values()),
    PET_TYPE(PetType.values()),
    DRIVER_LICENSE(DriverLicense.values());

    private final List<String> options;

    SurveyTargetItem(ProfileOption[] options) {
        this.options = Arrays.stream(options).map(ProfileOption::name).toList();
    }

    static boolean accepts(String item, Collection<String> values) {
        return Arrays.stream(values()).anyMatch(option -> option.name().equals(item)
                && values.stream().allMatch(value -> value != null && option.options.contains(value)));
    }

    List<String> restrictedOptions(Collection<String> selected) {
        if (selected.size() == options.size() && selected.containsAll(options)) {
            return List.of();
        }
        return options.stream().filter(selected::contains).toList();
    }
}
