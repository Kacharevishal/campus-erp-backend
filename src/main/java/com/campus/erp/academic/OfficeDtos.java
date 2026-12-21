package com.campus.erp.academic;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class OfficeDtos {

    private OfficeDtos() {
    }

    public record NameRequest(@NotBlank String name) {
    }

    public record IdRequest(@NotNull Long id) {
    }

    public record DepartmentResponse(Long id, String name, Long hodEmployeeId, String hodName) {
    }

    public record ProgramRequest(@NotNull Long departmentId, @NotBlank String name) {
    }

    public record ProgramResponse(Long id, Long departmentId, String name) {
    }

    public record SemesterRequest(@NotNull Long programId, @NotNull Long academicYearId, @NotNull Integer number, @NotNull LocalDate startDate, @NotNull LocalDate endDate) {
    }

    public record SemesterResponse(Long id, Long programId, int number, LocalDate startDate, LocalDate endDate) {
    }

    public record SubjectPlacement(@NotNull Long departmentId, BigDecimal credits) {
    }

    public record LessonRequest(@NotBlank String title, String body) {
    }

    public record LessonResponse(Long id, Long employeeId, String employeeName, String title, String status) {
    }

    public record CourseEnrollmentRequest(@NotNull Long studentId, @NotNull Long offeringId) {
    }

    public record StudentLine(Long id, String name, String admissionNo) {
    }

    public record ResultLine(Long studentId, String subject, String assessment, BigDecimal marks, BigDecimal maxMarks) {
    }

    public record AttendanceLine(Long studentId, String subject, LocalDate date, String status) {
    }

    public record SectionOverview(Long sectionId, String sectionName, List<StudentLine> students, List<ResultLine> results, List<AttendanceLine> attendance) {
    }

    public record SubjectTeacher(Long employeeId, String subject, String teacherName) {
    }
}
