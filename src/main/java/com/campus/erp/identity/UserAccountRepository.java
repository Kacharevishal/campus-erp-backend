package com.campus.erp.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    List<UserAccount> findByEmailIgnoreCase(String email);

    List<UserAccount> findByPhone(String phone);
}
