package com.campus.erp.people;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsBySchoolIdAndEmployeeCodeIgnoreCase(Long schoolId, String employeeCode);

    Page<Employee> findBySchoolIdOrderByNameAsc(Long schoolId, Pageable pageable);

    java.util.Optional<Employee> findByUserId(Long userId);

    long countByReportsToId(Long reportsToId);

    List<Employee> findBySchoolIdAndEngagementAndStatusOrderByNameAsc(
            Long schoolId,
            String engagement,
            com.campus.erp.identity.RecordStatus status);

    java.util.Optional<Employee> findByIdAndSchool_Id(Long id, Long schoolId);

    @Query("""
            select e from Employee e
            join e.user u
            join UserRole ur on ur.user = u
            join ur.role r
            where e.school.id = :schoolId
              and r.code = 'PRINCIPAL'
              and e.status = com.campus.erp.identity.RecordStatus.ACTIVE
            """)
    List<Employee> findActivePrincipals(Long schoolId);
}
