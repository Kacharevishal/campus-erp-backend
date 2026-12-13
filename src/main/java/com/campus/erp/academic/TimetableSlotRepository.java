package com.campus.erp.academic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Long> {

    @Query("""
            select t from TimetableSlot t
            join t.offering o
            join o.academicYear y
            where y.school.id = :schoolId
            order by t.weekday, t.startTime
            """)
    List<TimetableSlot> findForSchool(Long schoolId);
}
