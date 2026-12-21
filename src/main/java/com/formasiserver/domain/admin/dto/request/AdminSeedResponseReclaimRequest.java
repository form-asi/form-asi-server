package com.formasiserver.domain.admin.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminSeedResponseReclaimRequest(@NotBlank @Size(max = 250) String reason) {
}
