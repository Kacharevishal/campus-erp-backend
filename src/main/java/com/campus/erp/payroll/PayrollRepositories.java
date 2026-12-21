package com.campus.erp.payroll;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

interface PayPeriodRepository extends JpaRepository<PayPeriod, Long> {
    List<PayPeriod> findBySchoolIdOrderByYearValueDescMonthValueDesc(Long schoolId);

    Optional<PayPeriod> findBySchoolIdAndYearValueAndMonthValue(Long schoolId, int yearValue, int monthValue);

    Optional<PayPeriod> findByIdAndSchoolId(Long id, Long schoolId);
}

interface SalarySlipRepository extends JpaRepository<SalarySlip, Long> {
    List<SalarySlip> findByPayPeriodIdOrderByIdAsc(Long payPeriodId);

    @Query("""
            select s from SalarySlip s
            join fetch s.payPeriod p
            join fetch s.employee e
            where e.id = :employeeId
              and s.schoolId = :schoolId
              and p.status = 'PUBLISHED'
            order by p.yearValue desc, p.monthValue desc
            """)
    List<SalarySlip> findPublishedForEmployee(Long schoolId, Long employeeId);

    Optional<SalarySlip> findByIdAndSchoolId(Long id, Long schoolId);
}

interface SalaryLineRepository extends JpaRepository<SalaryLine, Long> {
    List<SalaryLine> findBySalarySlipIdOrderByIdAsc(Long salarySlipId);
}
