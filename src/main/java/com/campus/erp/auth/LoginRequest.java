package com.campus.erp.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        String email,
        String phone,
        @NotBlank String password
) {
}
