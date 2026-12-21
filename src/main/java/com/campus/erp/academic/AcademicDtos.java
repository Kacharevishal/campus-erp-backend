package com.campus.erp.academic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public final class AcademicDtos {

    private AcademicDtos() {
    }

    public record CreateYearRequest(
            @NotBlank @Size(max = 50) String name,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate
    ) {
    }

    public record YearResponse(Long id, String name, LocalDate startDate, LocalDate endDate, String status) {
    }

    public record CreateClassRequest(@NotBlank @Size(max = 100) String name, @NotNull Integer sequence) {
    }

    public record ClassResponse(Long id, String name, int sequence) {
    }

    public record CreateSectionRequest(@NotNull Long classId, @NotBlank @Size(max = 50) String name, Long classTeacherEmployeeId) {
    }

    public record AssignTeacherRequest(@NotNull Long employeeId) {
    }

    public record SectionResponse(
            Long id,
            Long classId,
            String className,
            String name,
            Long classTeacherEmployeeId,
            String classTeacherName
    ) {
    }

    public record CreateSubjectRequest(@NotBlank @Size(max = 150) String name) {
    }

    public record SubjectResponse(Long id, String name) {
    }

    public record CreateOfferingRequest(
            @NotNull Long academicYearId,
            @NotNull Long subjectId,
            @NotNull Long sectionId,
            @NotNull Long teacherEmployeeId
    ) {
    }

    public record OfferingResponse(
            Long id,
            Long academicYearId,
            String academicYearName,
            Long subjectId,
            String subjectName,
            Long sectionId,
            String sectionName,
            Long teacherEmployeeId,
            String teacherName
    ) {
    }

    public record CreateSlotRequest(
            @NotNull Long offeringId,
            @NotNull @Min(1) @Max(7) Integer weekday,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime
    ) {
    }

    public record SlotResponse(
            Long id,
            Long offeringId,
            String offeringLabel,
            int weekday,
            LocalTime startTime,
            LocalTime endTime
    ) {
    }
}
