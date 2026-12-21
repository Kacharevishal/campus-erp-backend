package com.campus.erp.teaching;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public final class ExamDtos {
    private ExamDtos() {
    }

    public record ScheduleRequest(
            @NotNull Long academicYearId,
            @NotBlank String name,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            OffsetDateTime marksOpenAt,
            OffsetDateTime marksCloseAt
    ) {
    }

    public record WindowRequest(@NotNull OffsetDateTime marksOpenAt, @NotNull OffsetDateTime marksCloseAt) {
    }

    public record ScheduleResponse(Long id, String name, LocalDate startDate, LocalDate endDate, boolean published, OffsetDateTime marksOpenAt, OffsetDateTime marksCloseAt) {
    }
}
