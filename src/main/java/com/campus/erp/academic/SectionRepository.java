package com.campus.erp.academic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SectionRepository extends JpaRepository<Section, Long> {
    boolean existsBySchoolClassIdAndNameIgnoreCase(Long classId, String name);

    @Query("""
            select s from Section s
            join s.schoolClass c
            where c.school.id = :schoolId
            order by c.sequence, s.name
            """)
    List<Section> findForSchool(Long schoolId);
}
