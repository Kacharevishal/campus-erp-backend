package com.campus.erp.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface ProgramRepository extends JpaRepository<Program, Long> {
    List<Program> findByDepartment_School_IdOrderByNameAsc(Long schoolId);
}

interface SemesterRepository extends JpaRepository<Semester, Long> {
    List<Semester> findByProgram_Department_School_IdOrderByNumberAsc(Long schoolId);
}

interface LessonPlanRepository extends JpaRepository<LessonPlan, Long> {
    List<LessonPlan> findByEmployee_School_IdOrderByIdDesc(Long schoolId);
}

interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {
}
