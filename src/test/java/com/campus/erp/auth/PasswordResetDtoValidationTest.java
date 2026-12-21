package com.campus.erp.auth;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordResetDtoValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void rejectsInvalidEmailOnRequest() {
        Set<ConstraintViolation<PasswordResetRequest>> violations =
                validator.validate(new PasswordResetRequest("not-an-email"));
        assertFalse(violations.isEmpty());
    }

    @Test
    void rejectsShortPasswordOnConfirm() {
        Set<ConstraintViolation<PasswordResetConfirmRequest>> violations =
                validator.validate(new PasswordResetConfirmRequest("a@b.com", "123456", "short"));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("newPassword")));
    }
}
