package com.campus.erp.teaching;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    Optional<AttendanceSession> findByOfferingIdAndSessionDateAndPeriod(Long offeringId, LocalDate sessionDate, short period);

    @Query("""
            select s from AttendanceSession s
            where s.offering.academicYear.school.id = :schoolId
              and s.sessionDate between :start and :end
            """)
    List<AttendanceSession> findInRange(Long schoolId, LocalDate start, LocalDate end);
}

interface AttendanceMarkRepository extends JpaRepository<AttendanceMark, AttendanceMark.Key> {
    List<AttendanceMark> findBySessionId(Long sessionId);
    List<AttendanceMark> findByStudentId(Long studentId);
}

interface HomeworkRepository extends JpaRepository<Homework, Long> {
    List<Homework> findByOfferingIdOrderByDueAtAsc(Long offeringId);

    @Query("""
            select h from Homework h
            where h.offering.section.id = :sectionId
              and h.offering.academicYear.id = :yearId
            order by h.dueAt
            """)
    List<Homework> findForSection(Long sectionId, Long yearId);
}

interface HomeworkSubmissionRepository extends JpaRepository<HomeworkSubmission, Long> {
    Optional<HomeworkSubmission> findByHomeworkIdAndStudentId(Long homeworkId, Long studentId);
}

interface MaterialRepository extends JpaRepository<Material, Long> {
    List<Material> findByOfferingId(Long offeringId);

    @Query("""
            select m from Material m
            where m.offering.section.id = :sectionId
              and m.offering.academicYear.id = :yearId
            """)
    List<Material> findForSection(Long sectionId, Long yearId);
}

interface ExamScheduleRepository extends JpaRepository<ExamSchedule, Long> {
    List<ExamSchedule> findByAcademicYearIdOrderByStartDateAsc(Long academicYearId);
}

interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    List<Assessment> findByOfferingIdOrderByNameAsc(Long offeringId);
}

interface ScoreRepository extends JpaRepository<Score, Score.Key> {
    List<Score> findByAssessmentId(Long assessmentId);
    List<Score> findByStudentId(Long studentId);
    Optional<Score> findByAssessmentIdAndStudentId(Long assessmentId, Long studentId);
}

interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {
    List<CalendarEvent> findBySchoolIdAndEventDateBetweenOrderByEventDateAsc(Long schoolId, LocalDate start, LocalDate end);
    List<CalendarEvent> findBySchoolIdOrderByEventDateAsc(Long schoolId);
}
