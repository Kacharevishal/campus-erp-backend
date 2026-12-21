package com.campus.erp.library;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class LibraryDtos {
    private LibraryDtos() {
    }

    public record BookRequest(@NotBlank String title, String author, String isbn, String publisher, String category) {
    }

    public record BookResponse(Long id, String title, String author, String isbn, boolean active) {
    }

    public record CopyRequest(@NotBlank String copyCode) {
    }

    public record LoanRequest(@NotNull Long copyId, @NotNull Long studentId) {
    }

    public record LoanResponse(Long id, Long studentId, String title, String copyCode, LocalDate issuedOn, LocalDate dueOn, LocalDate returnedOn, BigDecimal fine) {
    }

    public record RuleRequest(@NotNull Integer loanDays, @NotNull BigDecimal finePerDay) {
    }
}
