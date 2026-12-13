package com.campus.erp.admission;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AdmissionDtos {

    private AdmissionDtos() {
    }

    public record CreateEnquiryRequest(@NotBlank @Size(max = 200) String applicantName, @Size(max = 30) String phone, String notes) {
    }

    public record EnquiryResponse(Long id, String applicantName, String phone, String notes, String status) {
    }

    public record CreateApplicationRequest(Long enquiryId, @NotBlank @Size(max = 200) String applicantName, @NotNull Long academicYearId, @NotNull Long sectionId) {
    }

    public record ApplicationResponse(Long id, String applicantName, Long academicYearId, Long sectionId, String status) {
    }

    public record ParentLink(
            @NotBlank String name,
            @NotBlank String email,
            @Size(max = 30) String phone,
            String password,
            @NotBlank String relation,
            Boolean primary
    ) {
    }

    public record EnrollRequest(
            @NotBlank String admissionNo,
            @NotBlank String email,
            @Size(max = 30) String phone,
            @NotBlank @Size(min = 8, max = 100) String password,
            String emergencyContactName,
            String emergencyContactPhone,
            @NotNull @Valid List<ParentLink> parents
    ) {
    }

    public record StudentResponse(Long id, String name, String admissionNo, String status, Long sectionId, String sectionName) {
    }

    public record EmergencyResponse(String name, String phone) {
    }

    public record TransferRequest(@NotNull Long sectionId) {
    }

    public record PromotionDecision(@NotNull Long studentId, @NotBlank String outcome, Long nextSectionId) {
    }

    public record CloseYearRequest(@NotNull Long nextYearId, @NotNull @Valid List<PromotionDecision> decisions) {
    }
}
