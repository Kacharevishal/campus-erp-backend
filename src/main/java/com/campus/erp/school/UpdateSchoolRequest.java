package com.campus.erp.school;

import com.campus.erp.identity.RecordStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateSchoolRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 50) @Pattern(regexp = "[A-Za-z0-9-]+", message = "may use letters, numbers, and hyphens") String code,
        @NotNull SchoolLevel level,
        @NotNull RecordStatus status
) {
}
