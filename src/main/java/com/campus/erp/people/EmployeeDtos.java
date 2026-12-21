package com.campus.erp.people;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class EmployeeDtos {

    private EmployeeDtos() {
    }

    public record CreateEmployeeRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 50) String employeeCode,
            @Size(max = 30) String phone,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank String roleCode,
            Long reportsToEmployeeId,
            @Size(max = 200) String qualification,
            Long departmentId,
            @Size(max = 100) String designation,
            LocalDate joiningDate,
            String engagement,
            Long vendorId
    ) {
    }

    public record ManagerRequest(Long reportsToEmployeeId) {
    }

    public record UpdateEmployeeRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 50) String employeeCode,
            @Size(max = 30) String phone,
            @NotBlank @Email String email,
            /** Optional; omit or blank to keep the current password. */
            @Size(max = 100) String password,
            @NotBlank String roleCode,
            Long departmentId,
            @Size(max = 100) String designation
    ) {
    }

    public record EmployeeResponse(
            Long id,
            String name,
            String employeeCode,
            String phone,
            String email,
            String roleCode,
            Long reportsToEmployeeId,
            String engagement,
            Long departmentId,
            Long vendorId
    ) {
    }
}
