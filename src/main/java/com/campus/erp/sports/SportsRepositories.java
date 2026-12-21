package com.campus.erp.sports;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface SportsEventRepository extends JpaRepository<SportsEvent, Long> {
    List<SportsEvent> findBySchoolIdOrderByEventDateDesc(Long schoolId);
}

interface SportsResultRepository extends JpaRepository<SportsResult, Long> {
    List<SportsResult> findByStudentIdOrderByIdDesc(Long studentId);
}
