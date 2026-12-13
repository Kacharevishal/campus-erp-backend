package com.campus.erp.teaching;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public final class TeachingDtos {

    private TeachingDtos() {
    }

    public record MarkLine(@NotNull Long studentId, @NotBlank String status) {
    }

    public record TakeAttendanceRequest(@NotNull Long offeringId, @NotNull LocalDate sessionDate, @NotNull Integer period, @NotNull List<MarkLine> marks) {
    }

    public record DayCell(LocalDate date, String status) {
    }

    public record MonthAttendance(int workingDays, int presentDays, List<DayCell> days) {
    }

    public record HomeworkRequest(@NotNull Long offeringId, @NotBlank String title, @NotNull OffsetDateTime dueAt) {
    }

    public record HomeworkResponse(Long id, Long offeringId, String title, OffsetDateTime dueAt, boolean hasFile) {
    }

    public record MaterialResponse(Long id, Long offeringId, String title) {
    }

    public record AssessmentRequest(@NotNull Long offeringId, @NotBlank String name, @NotNull BigDecimal maxMarks) {
    }

    public record ScoreLine(@NotNull Long studentId, @NotNull BigDecimal marks) {
    }

    public record ScoresRequest(@NotNull List<ScoreLine> scores) {
    }

    public record AssessmentResponse(Long id, String name, BigDecimal maxMarks, String status) {
    }

    public record ResultResponse(Long assessmentId, String name, BigDecimal marks, BigDecimal maxMarks) {
    }

    public record CalendarRequest(@NotNull LocalDate eventDate, @NotBlank String kind, @NotBlank String title) {
    }

    public record CalendarResponse(Long id, LocalDate eventDate, String kind, String title) {
    }

    public record SlotResponse(Long id, String subjectName, int weekday, LocalTime startTime, LocalTime endTime) {
    }
}
