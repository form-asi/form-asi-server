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
import com.formasiserver.domain.user.entity.profile.Region;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.jspecify.annotations.Nullable;

@Schema(description = "저장된 내 프로필입니다. 입력하지 않은 선택 항목은 null이며, 비어 있는 목록은 빈 배열입니다.")
public record UserProfileResponse(
        @Schema(description = "닉네임", example = "폼앗이24")
        @Nullable String nickname,
        @Schema(description = "만 나이", example = "24")
        @Nullable Integer age,
        @Schema(description = "성별 코드", example = "FEMALE")
        Gender gender,
        @Schema(description = "직업 코드", example = "EMPLOYEE")
        Occupation occupation,
        @Schema(description = "직업의 기타 직접 입력값")
        @Nullable String occupationOther,
        @Schema(description = "선택한 분야 코드 목록", example = "[\"DESIGN\"]")
        List<Field> fields,
        @Schema(description = "분야의 기타 직접 입력값")
        @Nullable String fieldOther,
        @Schema(description = "거주 지역 코드", example = "SEOUL")
        @Nullable Region region,
        @Schema(description = "가구 구성 코드", example = "LIVING_ALONE")
        @Nullable HouseholdComposition householdComposition,
        @Schema(description = "가구 구성의 기타 직접 입력값")
        @Nullable String householdCompositionOther,
        @Schema(description = "가구원 수 코드", example = "ONE")
        @Nullable HouseholdSize householdSize,
        @Schema(description = "혼인 상태 코드", example = "UNMARRIED")
        @Nullable MaritalStatus maritalStatus,
        @Schema(description = "혼인 상태의 기타 직접 입력값")
        @Nullable String maritalStatusOther,
        @Schema(description = "자녀 수 코드", example = "NONE")
        @Nullable ChildrenCount childrenCount,
        @Schema(description = "반려동물 양육 경험 코드", example = "CURRENT")
        @Nullable PetExperience petExperience,
        @Schema(description = "선택한 반려동물 종류 코드 목록", example = "[\"DOG\"]")
        List<PetType> pets,
        @Schema(description = "운전면허 보유 상태 코드", example = "CLASS_2")
        @Nullable DriverLicense driverLicense
) {
}
