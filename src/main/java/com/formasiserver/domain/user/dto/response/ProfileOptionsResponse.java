package com.formasiserver.domain.user.dto.response;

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
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Arrays;
import java.util.List;

@Schema(description = "프로필 입력에 사용할 항목별 선택지 목록")
public record ProfileOptionsResponse(
        @Schema(description = "성별 선택지")
        List<Choice> genders,
        @Schema(description = "직업 선택지")
        List<Choice> occupations,
        @Schema(description = "분야 선택지")
        List<Choice> fields,
        @Schema(description = "거주 지역 선택지")
        List<Choice> regions,
        @Schema(description = "가구 구성 선택지")
        List<Choice> householdCompositions,
        @Schema(description = "가구원 수 선택지")
        List<Choice> householdSizes,
        @Schema(description = "혼인 상태 선택지")
        List<Choice> maritalStatuses,
        @Schema(description = "자녀 수 선택지")
        List<Choice> childrenCounts,
        @Schema(description = "반려동물 양육 경험 선택지")
        List<Choice> petExperiences,
        @Schema(description = "반려동물 종류 선택지")
        List<Choice> petTypes,
        @Schema(description = "운전면허 보유 상태 선택지")
        List<Choice> driverLicenses
) {

    public static ProfileOptionsResponse fromOptions() {
        return new ProfileOptionsResponse(
                choices(Gender.values()),
                choices(Occupation.values()),
                choices(Field.values()),
                choices(Region.values()),
                choices(HouseholdComposition.values()),
                choices(HouseholdSize.values()),
                choices(MaritalStatus.values()),
                choices(ChildrenCount.values()),
                choices(PetExperience.values()),
                choices(PetType.values()),
                choices(DriverLicense.values())
        );
    }

    private static List<Choice> choices(ProfileOption[] options) {
        return Arrays.stream(options)
                .map(option -> new Choice(option.name(), option.getLabel()))
                .toList();
    }

    public record Choice(
            @Schema(description = "프로필 저장 요청에 사용할 값", example = "FEMALE") String code,
            @Schema(description = "사용자에게 표시할 이름", example = "여") String label
    ) {
    }
}
