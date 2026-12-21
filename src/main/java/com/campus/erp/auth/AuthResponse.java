package com.campus.erp.auth;

import java.util.List;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        String tokenType,
        UserInfo user
) {
    public static final String TOKEN_TYPE = "Bearer";

    public record UserInfo(
            Long id,
            String email,
            String phone,
            List<String> roles,
            Long schoolId,
            String schoolName,
            boolean mustChangePassword,
            List<String> permissions,
            String username,
            Long linkedEmployeeId,
            String employeeName,
            long directReports
    ) {
    }
}
