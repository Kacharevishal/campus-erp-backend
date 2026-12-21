package com.campus.erp.hr;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class HrDtos {
    private HrDtos() {
    }

    public record LeaveRequestBody(Long studentId, @NotNull LocalDate fromDate, @NotNull LocalDate toDate, @NotBlank String reason, String leaveType) {
    }

    public record LeaveResponse(Long id, Long studentId, Long employeeId, String leaveType, LocalDate fromDate, LocalDate toDate, String reason, String status) {
    }

    public record DecisionRequest(boolean approved, String note) {
    }

    public record BalanceRequest(@NotNull Long employeeId, @NotBlank String leaveType, @NotNull BigDecimal daysRemaining) {
    }

    public record BalanceResponse(String leaveType, BigDecimal daysRemaining) {
    }

    public record AttendanceRequest(@NotNull Long employeeId, @NotNull LocalDate sessionDate, @NotBlank String status) {
    }

    public record AttendanceResponse(LocalDate sessionDate, String status) {
    }

    public record DocumentResponse(Long id, String docType) {
    }
}
