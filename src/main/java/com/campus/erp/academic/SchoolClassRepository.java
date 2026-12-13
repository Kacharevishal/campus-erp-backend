package com.campus.erp.academic;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {
    Page<SchoolClass> findBySchoolIdOrderBySequenceAsc(Long schoolId, Pageable pageable);
    boolean existsBySchoolIdAndNameIgnoreCase(Long schoolId, String name);
}
