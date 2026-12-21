package com.campus.erp.finance;

import com.campus.erp.finance.FinanceDtos.PlanItem;
import com.campus.erp.finance.FinanceDtos.PlanRequest;
import com.campus.erp.finance.FinanceDtos.ReceiptRequest;
import com.campus.erp.teaching.TeachingDtos.MarkLine;
import com.campus.erp.teaching.TeachingDtos.TakeAttendanceRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceDtosValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void rejectsNegativeReceiptAmount() {
        ReceiptRequest request = new ReceiptRequest(new BigDecimal("-1.00"), "CASH");
        Set<ConstraintViolation<ReceiptRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty());
    }

    @Test
    void cascadesValidationToPlanItems() {
        PlanRequest request = new PlanRequest(1L, 2L, "Tuition", List.of(new PlanItem(null, new BigDecimal("100.00"))));
        Set<ConstraintViolation<PlanRequest>> violations = validator.validate(request);
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().contains("feeHeadId")));
    }

    @Test
    void cascadesValidationToAttendanceMarks() {
        TakeAttendanceRequest request = new TakeAttendanceRequest(
                1L, LocalDate.now(), 1, List.of(new MarkLine(null, "PRESENT")));
        Set<ConstraintViolation<TakeAttendanceRequest>> violations = validator.validate(request);
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().contains("studentId")));
    }
}
