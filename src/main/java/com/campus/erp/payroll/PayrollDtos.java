package com.campus.erp.payroll;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class PayrollDtos {

    private PayrollDtos() {
    }

    public record DeductionLine(
            @NotBlank String code,
            @NotNull @DecimalMin("0.00") BigDecimal amount
    ) {
    }

    public record RunPayrollRequest(
            @NotNull @Min(2000) @Max(2100) Integer year,
            @NotNull @Min(1) @Max(12) Integer month,
            List<Long> employeeIds,
            @NotNull @DecimalMin("0.01") BigDecimal basicSalary,
            @NotNull @Valid List<DeductionLine> deductions
    ) {
    }

    public record PayPeriodResponse(
            Long id,
            int year,
            int month,
            String status,
            OffsetDateTime runAt,
            int slipCount
    ) {
    }

    public record SalaryLineResponse(String lineType, String code, BigDecimal amount) {
    }

    public record SalarySlipResponse(
            Long id,
            Long payPeriodId,
            int year,
            int month,
            Long employeeId,
            String employeeName,
            String employeeCode,
            BigDecimal grossAmount,
            BigDecimal deductionAmount,
            BigDecimal netAmount,
            List<SalaryLineResponse> lines
    ) {
    }
}
