package com.campus.erp.finance;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class FinanceDtos {
    private FinanceDtos() {
    }

    public record HeadRequest(@NotBlank String name) {}
    public record HeadResponse(Long id, String name) {}
    public record PlanItem(
            @NotNull Long feeHeadId,
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount
    ) {}
    public record PlanRequest(
            @NotNull Long academicYearId,
            @NotNull Long classId,
            @NotBlank String name,
            @NotNull @Valid List<PlanItem> items
    ) {}
    public record PlanResponse(Long id, String name, Long classId, Long academicYearId) {}
    public record ConcessionRequest(
            @NotNull Long studentId,
            @NotNull Long feePlanItemId,
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount
    ) {}
    public record GenerateRequest(@NotNull LocalDate dueDate) {}
    public record InvoiceResponse(Long id, Long studentId, String studentName, LocalDate dueDate, String status, BigDecimal outstanding) {}
    public record ReceiptRequest(
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
            @NotBlank String method
    ) {}
    public record ReceiptResponse(Long id, BigDecimal amount, String method) {}
    public record PayRequest(
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount
    ) {}
    public record PayStartResponse(String gatewayRef, BigDecimal amount) {}
    public record ConfirmRequest(@NotBlank String gatewayRef, @NotBlank String signature) {}
    public record RefundRequest(
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
            @NotBlank String reason
    ) {}
    public record ExpenseRequest(
            @NotBlank String category,
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
            @NotNull LocalDate spentOn
    ) {}
    public record ExpenseResponse(Long id, String category, BigDecimal amount, LocalDate spentOn) {}
    public record DefaulterResponse(Long studentId, String studentName, String admissionNo, BigDecimal outstanding) {}
    public record LimitRequest(
            @NotNull @DecimalMin(value = "0.00", message = "Amount cannot be negative") BigDecimal amount
    ) {}
}
