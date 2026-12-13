package com.campus.erp.academic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OfferingRepository extends JpaRepository<Offering, Long> {
    boolean existsByAcademicYearIdAndSubjectIdAndSectionId(Long yearId, Long subjectId, Long sectionId);

    @Query("""
            select o from Offering o
            join o.academicYear y
            where y.school.id = :schoolId
            order by y.name, o.subject.name
            """)
    List<Offering> findForSchool(Long schoolId);
}
