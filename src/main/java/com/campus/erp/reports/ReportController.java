package com.campus.erp.reports;

import com.campus.erp.academic.AcademicYear;
import com.campus.erp.finance.FinanceService;
import com.campus.erp.school.SchoolAccess;
import jakarta.persistence.EntityManager;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final SchoolAccess access;
    private final EntityManager entityManager;
    private final FinanceService financeService;

    public ReportController(SchoolAccess access, EntityManager entityManager, FinanceService financeService) {
        this.access = access;
        this.entityManager = entityManager;
        this.financeService = financeService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('attendance.read') and hasAuthority('results.read') and hasAuthority('fees.read')")
    public Summary summary() {
        Long schoolId = access.requireSchool().getId();
        long present = count("present", schoolId);
        long absent = count("absent", schoolId);
        long released = entityManager.createQuery("""
                        select count(a) from Assessment a
                        where a.status = 'RELEASED'
                          and a.offering.academicYear.school.id = :schoolId
                          and a.offering.academicYear.status = :active
                        """, Long.class)
                .setParameter("schoolId", schoolId)
                .setParameter("active", AcademicYear.Status.ACTIVE)
                .getSingleResult();
        BigDecimal dues = financeService.duesForActiveYear(schoolId);
        return new Summary(present, absent, released, dues);
    }

    private long count(String status, Long schoolId) {
        return entityManager.createQuery("""
                        select count(m) from AttendanceMark m
                        where m.status = :status
                          and m.sessionId in (
                            select s.id from AttendanceSession s
                            where s.offering.academicYear.school.id = :schoolId
                              and s.offering.academicYear.status = :active
                          )
                        """, Long.class)
                .setParameter("status", status)
                .setParameter("schoolId", schoolId)
                .setParameter("active", AcademicYear.Status.ACTIVE)
                .getSingleResult();
    }

    public record Summary(long presentMarks, long absentMarks, long releasedAssessments, BigDecimal feeDues) {
    }
}
