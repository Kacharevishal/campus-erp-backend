package com.campus.erp.identity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    List<UserRole> findByUser_Id(Long userId);

    @Query("""
            select distinct r.code
            from UserRole ur
            join ur.role r
            where ur.user.id = :userId
            """)
    List<String> findRoleCodes(Long userId);

    @Query("""
            select distinct p.code
            from UserRole ur
            join ur.role r
            join r.permissions p
            where ur.user.id = :userId
            """)
    List<String> findPermissionCodes(Long userId);
}
