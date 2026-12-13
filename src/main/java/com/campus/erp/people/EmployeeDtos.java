package com.campus.erp.people;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class EmployeeDtos {

    private EmployeeDtos() {
    }

    public record CreateEmployeeRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 50) String employeeCode,
            @Size(max = 30) String phone,
            @NotBlank String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank String roleCode,
            Long reportsToEmployeeId,
            @Size(max = 200) String qualification
    ) {
    }

    public record ManagerRequest(Long reportsToEmployeeId) {
    }

    public record EmployeeResponse(
            Long id,
            String name,
            String employeeCode,
            String phone,
            String email,
            String roleCode,
            Long reportsToEmployeeId,
            String engagement
    ) {
    }
}
