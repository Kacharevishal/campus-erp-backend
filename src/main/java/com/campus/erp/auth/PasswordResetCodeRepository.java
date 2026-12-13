package com.campus.erp.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, Long> {

    List<PasswordResetCode> findByUserIdAndUsedFalse(Long userId);
}
