package com.campus.erp.teaching;

import com.campus.erp.academic.AcademicYear;
import com.campus.erp.academic.AcademicYearRepository;
import com.campus.erp.academic.OfficeDtos.SubjectTeacher;
import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Enrollment;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import com.campus.erp.teaching.ExamDtos.ScheduleRequest;
import com.campus.erp.teaching.ExamDtos.ScheduleResponse;
import com.campus.erp.teaching.ExamDtos.WindowRequest;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExamService {

    private final ExamScheduleRepository schedules;
    private final AcademicYearRepository years;
    private final AdmissionService admissionService;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public ExamService(
            ExamScheduleRepository schedules,
            AcademicYearRepository years,
            AdmissionService admissionService,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.schedules = schedules;
        this.years = years;
        this.admissionService = admissionService;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public ScheduleResponse create(ScheduleRequest request) {
        School school = access.requireSchool();
        AcademicYear year = years.findById(request.academicYearId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Academic year not found"));
        if (request.startDate().isAfter(request.endDate())) {
            throw ApiException.badRequest("The exam must end on or after it starts");
        }
        ExamSchedule schedule = new ExamSchedule();
        schedule.setAcademicYear(year);
        schedule.setName(request.name().trim());
        schedule.setStartDate(request.startDate());
        schedule.setEndDate(request.endDate());
        schedule.setMarksOpenAt(request.marksOpenAt());
        schedule.setMarksCloseAt(request.marksCloseAt());
        schedules.save(schedule);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "exam_schedule", schedule.getId());
        return toResponse(schedule);
    }

    @Transactional
    public ScheduleResponse setWindow(Long id, WindowRequest request) {
        ExamSchedule schedule = requireSchedule(id);
        if (request.marksOpenAt().isAfter(request.marksCloseAt())) {
            throw ApiException.badRequest("The window must close after it opens");
        }
        schedule.setMarksOpenAt(request.marksOpenAt());
        schedule.setMarksCloseAt(request.marksCloseAt());
        auditService.record(schedule.getAcademicYear().getSchool().getId(), access.actor().getId(), "UPDATE", "exam_schedule", schedule.getId());
        return toResponse(schedule);
    }

    @Transactional
    public ScheduleResponse publish(Long id) {
        ExamSchedule schedule = requireSchedule(id);
        schedule.setPublished(true);
        auditService.record(schedule.getAcademicYear().getSchool().getId(), access.actor().getId(), "UPDATE", "exam_schedule", schedule.getId());
        return toResponse(schedule);
    }

    @Transactional(readOnly = true)
    public List<ScheduleResponse> list(Long studentId) {
        if (access.has("exams.schedule")) {
            School school = access.requireSchool();
            return entityManager.createQuery("""
                            select s from ExamSchedule s
                            where s.academicYear.school.id = :schoolId
                            order by s.startDate
                            """, ExamSchedule.class)
                    .setParameter("schoolId", school.getId())
                    .getResultList()
                    .stream().map(this::toResponse).toList();
        }
        Student student = admissionService.requireOwnChild(studentId);
        Enrollment enrollment = activeEnrollment(student.getId());
        return schedules.findByAcademicYearIdOrderByStartDateAsc(enrollment.getAcademicYear().getId()).stream()
                .filter(ExamSchedule::isPublished)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectTeacher> subjectTeachers(Long studentId) {
        Student student = admissionService.requireOwnChild(studentId);
        Enrollment enrollment = activeEnrollment(student.getId());
        return entityManager.createQuery("""
                        select o from Offering o
                        where o.section.id = :sectionId and o.academicYear.id = :yearId
                        order by o.subject.name
                        """, com.campus.erp.academic.Offering.class)
                .setParameter("sectionId", enrollment.getSection().getId())
                .setParameter("yearId", enrollment.getAcademicYear().getId())
                .getResultList()
                .stream()
                .map(offering -> new SubjectTeacher(offering.getTeacher().getId(), offering.getSubject().getName(), offering.getTeacher().getName()))
                .toList();
    }

    private ExamSchedule requireSchedule(Long id) {
        School school = access.requireSchool();
        return schedules.findById(id)
                .filter(item -> item.getAcademicYear().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Exam schedule not found"));
    }

    private Enrollment activeEnrollment(Long studentId) {
        return entityManager.createQuery("""
                        select e from Enrollment e
                        where e.student.id = :studentId and e.status = 'ACTIVE'
                        """, Enrollment.class)
                .setParameter("studentId", studentId)
                .getResultStream()
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("The student has no active enrollment"));
    }

    private ScheduleResponse toResponse(ExamSchedule schedule) {
        return new ScheduleResponse(schedule.getId(), schedule.getName(), schedule.getStartDate(), schedule.getEndDate(), schedule.isPublished(), schedule.getMarksOpenAt(), schedule.getMarksCloseAt());
    }
}
