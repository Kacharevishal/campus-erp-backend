package com.campus.erp.vendor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class VendorDtos {
    private VendorDtos() {
    }

    public record VendorRequest(
            @NotBlank String vendorType,
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 200) String contactPerson,
            @NotBlank @Size(max = 30) String phone,
            @NotBlank @Size(max = 500) String address,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Size(max = 20) String pinCode,
            @NotBlank String category,
            @Size(max = 200) String email,
            @Size(max = 20) String pan,
            @Size(max = 30) String gstin,
            @Size(max = 200) String bankAccountName,
            @Size(max = 50) String bankAccountNo,
            @Size(max = 20) String ifsc,
            @Size(max = 500) String paymentTerms
    ) {
    }

    public record VendorResponse(
            Long id,
            String vendorType,
            String name,
            String contactPerson,
            String phone,
            String address,
            String city,
            String state,
            String pinCode,
            String category,
            String email,
            String pan,
            String gstin,
            String bankAccountName,
            String bankAccountNo,
            String ifsc,
            String paymentTerms,
            String status
    ) {
    }

    public record ContractRequest(
            @NotNull Long vendorId,
            @NotBlank @Size(max = 200) String title,
            @NotBlank String serviceType,
            @NotBlank @Size(max = 500) String description,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotNull BigDecimal hireAmount,
            @NotNull Long responsibleEmployeeId,
            String status
    ) {
    }

    public record ContractResponse(
            Long id,
            String contractNumber,
            String title,
            Long vendorId,
            String vendorName,
            String serviceType,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal hireAmount,
            Long responsibleEmployeeId,
            String responsiblePersonName,
            String status,
            boolean hasDocument
    ) {
    }

    public record InvoiceRequest(@NotNull LocalDate periodStart, @NotNull LocalDate periodEnd, @NotNull BigDecimal amount) {
    }

    public record InvoiceResponse(Long id, Long contractId, LocalDate periodStart, LocalDate periodEnd, BigDecimal amount, String status) {
    }

    public record PaymentRequest(@NotNull BigDecimal amount, @NotNull LocalDate paidOn, @NotBlank String method) {
    }
}
