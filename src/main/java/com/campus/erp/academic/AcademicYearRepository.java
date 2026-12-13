package com.campus.erp.academic;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    Page<AcademicYear> findBySchoolIdOrderByStartDateDesc(Long schoolId, Pageable pageable);
    List<AcademicYear> findBySchoolIdAndStatus(Long schoolId, AcademicYear.Status status);
    boolean existsBySchoolIdAndNameIgnoreCase(Long schoolId, String name);
}
