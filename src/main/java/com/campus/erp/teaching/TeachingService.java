package com.campus.erp.teaching;

import com.campus.erp.academic.Offering;
import com.campus.erp.academic.OfferingRepository;
import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Enrollment;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.files.FileStore;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import com.campus.erp.teaching.TeachingDtos.AssessmentRequest;
import com.campus.erp.teaching.TeachingDtos.AssessmentResponse;
import com.campus.erp.teaching.TeachingDtos.CalendarRequest;
import com.campus.erp.teaching.TeachingDtos.CalendarResponse;
import com.campus.erp.teaching.TeachingDtos.DayCell;
import com.campus.erp.teaching.TeachingDtos.HomeworkRequest;
import com.campus.erp.teaching.TeachingDtos.HomeworkResponse;
import com.campus.erp.teaching.TeachingDtos.MarkLine;
import com.campus.erp.teaching.TeachingDtos.MaterialResponse;
import com.campus.erp.teaching.TeachingDtos.MonthAttendance;
import com.campus.erp.teaching.TeachingDtos.ResultResponse;
import com.campus.erp.teaching.TeachingDtos.ScoreLine;
import com.campus.erp.teaching.TeachingDtos.ScoresRequest;
import com.campus.erp.teaching.TeachingDtos.SlotResponse;
import com.campus.erp.teaching.TeachingDtos.TakeAttendanceRequest;
import jakarta.persistence.EntityManager;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class TeachingService {

    private static final Set<String> STATUSES = Set.of("present", "absent", "late", "leave", "late_join", "not_available");

    private final AttendanceSessionRepository sessions;
    private final AttendanceMarkRepository marks;
    private final HomeworkRepository homework;
    private final HomeworkSubmissionRepository submissions;
    private final MaterialRepository materials;
    private final AssessmentRepository assessments;
    private final ExamScheduleRepository examSchedules;
    private final ScoreRepository scores;
    private final CalendarEventRepository events;
    private final OfferingRepository offerings;
    private final EmployeeRepository employees;
    private final AdmissionService admissionService;
    private final FileStore files;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public TeachingService(
            AttendanceSessionRepository sessions,
            AttendanceMarkRepository marks,
            HomeworkRepository homework,
            HomeworkSubmissionRepository submissions,
            MaterialRepository materials,
            AssessmentRepository assessments,
            ExamScheduleRepository examSchedules,
            ScoreRepository scores,
            CalendarEventRepository events,
            OfferingRepository offerings,
            EmployeeRepository employees,
            AdmissionService admissionService,
            FileStore files,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.sessions = sessions;
        this.marks = marks;
        this.homework = homework;
        this.submissions = submissions;
        this.materials = materials;
        this.assessments = assessments;
        this.examSchedules = examSchedules;
        this.scores = scores;
        this.events = events;
        this.offerings = offerings;
        this.employees = employees;
        this.admissionService = admissionService;
        this.files = files;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public void takeAttendance(TakeAttendanceRequest request) {
        Offering offering = requireTaughtOffering(request.offeringId());
        Employee teacher = currentEmployee();
        AttendanceSession session = sessions.findByOfferingIdAndSessionDateAndPeriod(
                offering.getId(), request.sessionDate(), request.period().shortValue()).orElseGet(() -> {
            AttendanceSession created = new AttendanceSession();
            created.setOffering(offering);
            created.setSessionDate(request.sessionDate());
            created.setPeriod(request.period().shortValue());
            created.setTakenBy(teacher);
            return sessions.save(created);
        });
        List<Long> enrolled = enrolledIds(offering);
        for (MarkLine line : request.marks()) {
            String status = line.status().trim().toLowerCase(Locale.ROOT);
            if (!STATUSES.contains(status)) {
                throw ApiException.badRequest("Unknown attendance status");
            }
            if (!enrolled.contains(line.studentId())) {
                throw ApiException.notFound("Student not found");
            }
            AttendanceMark existing = marks.findBySessionId(session.getId()).stream()
                    .filter(item -> item.getStudentId().equals(line.studentId()))
                    .findFirst()
                    .orElse(null);
            if (existing == null) {
                existing = new AttendanceMark();
                existing.setSessionId(session.getId());
                existing.setStudentId(line.studentId());
            }
            existing.setStatus(status);
            marks.save(existing);
        }
        auditService.record(offering.getAcademicYear().getSchool().getId(), access.actor().getId(), "CREATE", "attendance_session", session.getId());
    }

    @Transactional(readOnly = true)
    public MonthAttendance month(Long studentId, int year, int month) {
        Student student = admissionService.requireVisibleStudent(studentId);
        Enrollment enrollment = activeEnrollment(student.getId());
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();
        List<CalendarEvent> holidays = events.findBySchoolIdAndEventDateBetweenOrderByEventDateAsc(student.getSchool().getId(), start, end)
                .stream().filter(event -> "HOLIDAY".equals(event.getKind())).toList();
        List<AttendanceMark> studentMarks = marks.findByStudentId(student.getId());
        List<AttendanceSession> monthSessions = sessions.findInRange(student.getSchool().getId(), start, end);
        List<DayCell> days = new ArrayList<>();
        int working = 0;
        int present = 0;
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            String status = dayStatus(date, enrollment, holidays, studentMarks, monthSessions);
            if ("present".equals(status) || "late".equals(status) || "late_join".equals(status)) {
                present++;
            }
            if (isWorkingDay(date, enrollment, holidays)) {
                working++;
            }
            days.add(new DayCell(date, status));
        }
        return new MonthAttendance(working, present, days);
    }

    @Transactional
    public HomeworkResponse createHomework(HomeworkRequest request) {
        Offering offering = requireTaughtOffering(request.offeringId());
        Homework item = new Homework();
        item.setOffering(offering);
        item.setTitle(request.title().trim());
        item.setDueAt(request.dueAt());
        item.setCreatedBy(currentEmployee());
        homework.save(item);
        auditService.record(offering.getAcademicYear().getSchool().getId(), access.actor().getId(), "CREATE", "homework", item.getId());
        return homeworkResponse(item);
    }

    @Transactional(readOnly = true)
    public List<HomeworkResponse> listHomework(Long offeringId, Long studentId) {
        if (access.has("homework.write") && offeringId != null) {
            requireTaughtOffering(offeringId);
            return homework.findByOfferingIdOrderByDueAtAsc(offeringId).stream().map(this::homeworkResponse).toList();
        }
        Student student = admissionService.requireOwnChild(studentId);
        Enrollment enrollment = activeEnrollment(student.getId());
        return homework.findForSection(enrollment.getSection().getId(), enrollment.getAcademicYear().getId()).stream()
                .map(this::homeworkResponse).toList();
    }

    @Transactional
    public void submitHomework(Long homeworkId, Long studentId, MultipartFile file) {
        Student student = admissionService.requireOwnChild(studentId);
        Homework item = homework.findById(homeworkId).orElseThrow(() -> ApiException.notFound("Homework not found"));
        Enrollment enrollment = activeEnrollment(student.getId());
        if (!item.getOffering().getSection().getId().equals(enrollment.getSection().getId())) {
            throw ApiException.notFound("Homework not found");
        }
        HomeworkSubmission submission = submissions.findByHomeworkIdAndStudentId(homeworkId, student.getId()).orElseGet(HomeworkSubmission::new);
        submission.setHomework(item);
        submission.setStudent(student);
        if (file != null && !file.isEmpty()) {
            submission.setFileKey(files.save(file));
        }
        submission.setSubmittedAt(java.time.OffsetDateTime.now());
        submissions.save(submission);
        auditService.record(student.getSchool().getId(), access.actor().getId(), "CREATE", "homework_submission", submission.getId());
    }

    @Transactional
    public MaterialResponse createMaterial(Long offeringId, String title, MultipartFile file) {
        Offering offering = requireTaughtOffering(offeringId);
        Material material = new Material();
        material.setOffering(offering);
        material.setTitle(title.trim());
        material.setFileKey(files.save(file));
        material.setCreatedBy(currentEmployee());
        materials.save(material);
        auditService.record(offering.getAcademicYear().getSchool().getId(), access.actor().getId(), "CREATE", "material", material.getId());
        return new MaterialResponse(material.getId(), offering.getId(), material.getTitle());
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> listMaterials(Long offeringId, Long studentId) {
        if (access.has("materials.write") && offeringId != null) {
            requireTaughtOffering(offeringId);
            return materials.findByOfferingId(offeringId).stream()
                    .map(item -> new MaterialResponse(item.getId(), item.getOffering().getId(), item.getTitle())).toList();
        }
        Student student = admissionService.requireOwnChild(studentId);
        Enrollment enrollment = activeEnrollment(student.getId());
        return materials.findForSection(enrollment.getSection().getId(), enrollment.getAcademicYear().getId()).stream()
                .map(item -> new MaterialResponse(item.getId(), item.getOffering().getId(), item.getTitle())).toList();
    }

    @Transactional(readOnly = true)
    public Resource materialFile(Long id, Long studentId) {
        Material material = materials.findById(id).orElseThrow(() -> ApiException.notFound("Material not found"));
        if (access.has("materials.write")) {
            requireTaughtOffering(material.getOffering().getId());
        } else {
            Student student = admissionService.requireOwnChild(studentId);
            Enrollment enrollment = activeEnrollment(student.getId());
            if (!material.getOffering().getSection().getId().equals(enrollment.getSection().getId())) {
                throw ApiException.notFound("Material not found");
            }
        }
        return files.load(material.getFileKey());
    }

    @Transactional
    public AssessmentResponse createAssessment(AssessmentRequest request) {
        Offering offering = requireTaughtOffering(request.offeringId());
        Assessment assessment = new Assessment();
        assessment.setOffering(offering);
        assessment.setName(request.name().trim());
        assessment.setMaxMarks(request.maxMarks());
        assessment.setStatus("DRAFT");
        if (request.examScheduleId() != null) {
            ExamSchedule schedule = examSchedules.findById(request.examScheduleId())
                    .filter(item -> item.getAcademicYear().getId().equals(offering.getAcademicYear().getId()))
                    .orElseThrow(() -> ApiException.notFound("Exam schedule not found"));
            assessment.setExamSchedule(schedule);
        }
        assessments.save(assessment);
        auditService.record(offering.getAcademicYear().getSchool().getId(), access.actor().getId(), "CREATE", "assessment", assessment.getId());
        return new AssessmentResponse(assessment.getId(), assessment.getName(), assessment.getMaxMarks(), assessment.getStatus());
    }

    @Transactional
    public void enterScores(Long assessmentId, ScoresRequest request) {
        Assessment assessment = requireDraftAssessment(assessmentId);
        requireOpenWindow(assessment);
        List<Long> enrolled = enrolledIds(assessment.getOffering());
        for (ScoreLine line : request.scores()) {
            if (!enrolled.contains(line.studentId())) {
                throw ApiException.notFound("Student not found");
            }
            if (line.marks().compareTo(assessment.getMaxMarks()) > 0 || line.marks().signum() < 0) {
                throw ApiException.badRequest("Marks must be within the maximum");
            }
            Score score = scores.findByAssessmentIdAndStudentId(assessmentId, line.studentId()).orElseGet(Score::new);
            score.setAssessmentId(assessmentId);
            score.setStudentId(line.studentId());
            score.setMarks(line.marks());
            scores.save(score);
            auditService.record(assessment.getOffering().getAcademicYear().getSchool().getId(), access.actor().getId(), "CREATE", "score", line.studentId());
        }
    }

    @Transactional
    public AssessmentResponse release(Long assessmentId) {
        if (assessmentWillBeScheduled(assessmentId)) {
            if (!access.hasRole("EXAM_COORDINATOR")) {
                throw ApiException.notFound("Assessment not found");
            }
        } else if (!access.has("marks.publish") || (!access.hasRole("PRINCIPAL") && !access.hasRole("CLASS_TEACHER"))) {
            throw ApiException.notFound("Assessment not found");
        }
        School school = access.requireSchool();
        Assessment assessment = assessments.findById(assessmentId)
                .filter(item -> item.getOffering().getAcademicYear().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Assessment not found"));
        assessment.setStatus("RELEASED");
        auditService.record(school.getId(), access.actor().getId(), "UPDATE", "assessment", assessment.getId());
        return new AssessmentResponse(assessment.getId(), assessment.getName(), assessment.getMaxMarks(), assessment.getStatus());
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> results(Long studentId) {
        Student student = admissionService.requireVisibleStudent(studentId);
        boolean staff = access.has("marks.enter") || access.has("results.read") && !access.hasRole("STUDENT") && !access.hasRole("PARENT");
        return scores.findByStudentId(student.getId()).stream().map(score -> {
            Assessment assessment = assessments.findById(score.getAssessmentId()).orElse(null);
            if (assessment == null) {
                return null;
            }
            if (!staff && !"RELEASED".equals(assessment.getStatus())) {
                return null;
            }
            if (!assessment.getOffering().getAcademicYear().getSchool().getId().equals(student.getSchool().getId())) {
                return null;
            }
            return new ResultResponse(assessment.getId(), assessment.getName(), score.getMarks(), assessment.getMaxMarks());
        }).filter(item -> item != null).toList();
    }

    @Transactional
    public CalendarResponse createEvent(CalendarRequest request) {
        School school = access.requireSchool();
        String kind = request.kind().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("HOLIDAY", "EXAM", "EVENT").contains(kind)) {
            throw ApiException.badRequest("Kind must be HOLIDAY, EXAM, or EVENT");
        }
        CalendarEvent event = new CalendarEvent();
        event.setSchool(school);
        event.setEventDate(request.eventDate());
        event.setKind(kind);
        event.setTitle(request.title().trim());
        events.save(event);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "calendar_event", event.getId());
        return new CalendarResponse(event.getId(), event.getEventDate(), event.getKind(), event.getTitle());
    }

    @Transactional(readOnly = true)
    public List<CalendarResponse> listEvents() {
        return events.findBySchoolIdOrderByEventDateAsc(access.requireSchool().getId()).stream()
                .map(event -> new CalendarResponse(event.getId(), event.getEventDate(), event.getKind(), event.getTitle()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> timetable(Long studentId) {
        Student student = admissionService.requireOwnChild(studentId);
        Enrollment enrollment = activeEnrollment(student.getId());
        List<com.campus.erp.academic.TimetableSlot> slots = entityManager.createQuery("""
                        select t from TimetableSlot t
                        where t.offering.section.id = :sectionId
                          and t.offering.academicYear.id = :yearId
                        order by t.weekday, t.startTime
                        """, com.campus.erp.academic.TimetableSlot.class)
                .setParameter("sectionId", enrollment.getSection().getId())
                .setParameter("yearId", enrollment.getAcademicYear().getId())
                .getResultList();
        return slots.stream()
                .map(slot -> new SlotResponse(slot.getId(), slot.getOffering().getSubject().getName(), slot.getWeekday(), slot.getStartTime(), slot.getEndTime()))
                .toList();
    }

    private Offering requireTaughtOffering(Long offeringId) {
        Employee teacher = currentEmployee();
        Offering offering = offerings.findById(offeringId).orElseThrow(() -> ApiException.notFound("Offering not found"));
        if (!offering.getAcademicYear().getSchool().getId().equals(teacher.getSchool().getId())
                || !offering.getTeacher().getId().equals(teacher.getId())) {
            throw ApiException.notFound("Offering not found");
        }
        return offering;
    }

    private void requireOpenWindow(Assessment assessment) {
        ExamSchedule schedule = assessment.getExamSchedule();
        if (schedule == null) {
            return;
        }
        java.time.OffsetDateTime now = java.time.OffsetDateTime.now();
        if (schedule.getMarksOpenAt() == null || schedule.getMarksCloseAt() == null
                || now.isBefore(schedule.getMarksOpenAt()) || now.isAfter(schedule.getMarksCloseAt())) {
            throw ApiException.badRequest("The mark-entry window is closed");
        }
    }

    private boolean assessmentWillBeScheduled(Long assessmentId) {
        return assessments.findById(assessmentId).map(item -> item.getExamSchedule() != null).orElse(false);
    }

    private Assessment requireDraftAssessment(Long id) {
        Offering linked = assessments.findById(id).map(Assessment::getOffering).orElseThrow(() -> ApiException.notFound("Assessment not found"));
        requireTaughtOffering(linked.getId());
        Assessment assessment = assessments.findById(id).orElseThrow();
        if (!"DRAFT".equals(assessment.getStatus())) {
            throw ApiException.badRequest("Released marks cannot be changed");
        }
        return assessment;
    }

    private Employee currentEmployee() {
        return employees.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private List<Long> enrolledIds(Offering offering) {
        return entityManager.createQuery("""
                        select e.student.id from Enrollment e
                        where e.section.id = :sectionId
                          and e.academicYear.id = :yearId
                          and e.status = 'ACTIVE'
                        """, Long.class)
                .setParameter("sectionId", offering.getSection().getId())
                .setParameter("yearId", offering.getAcademicYear().getId())
                .getResultList();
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

    private String dayStatus(LocalDate date, Enrollment enrollment, List<CalendarEvent> holidays, List<AttendanceMark> studentMarks, List<AttendanceSession> monthSessions) {
        if (date.isBefore(enrollment.getAcademicYear().getStartDate()) || date.isAfter(enrollment.getAcademicYear().getEndDate())) {
            return "outside";
        }
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return "weekend";
        }
        if (holidays.stream().anyMatch(event -> event.getEventDate().equals(date))) {
            return "holiday";
        }
        List<Long> sessionIds = monthSessions.stream()
                .filter(session -> session.getSessionDate().equals(date))
                .filter(session -> session.getOffering().getSection().getId().equals(enrollment.getSection().getId()))
                .map(AttendanceSession::getId)
                .toList();
        List<String> statuses = studentMarks.stream()
                .filter(mark -> sessionIds.contains(mark.getSessionId()))
                .map(AttendanceMark::getStatus)
                .toList();
        if (statuses.isEmpty()) {
            return "not_available";
        }
        if (statuses.contains("absent")) return "absent";
        if (statuses.contains("late_join")) return "late_join";
        if (statuses.contains("late")) return "late";
        if (statuses.contains("leave")) return "leave";
        if (statuses.contains("present")) return "present";
        return "not_available";
    }

    private boolean isWorkingDay(LocalDate date, Enrollment enrollment, List<CalendarEvent> holidays) {
        if (date.isBefore(enrollment.getAcademicYear().getStartDate()) || date.isAfter(enrollment.getAcademicYear().getEndDate())) {
            return false;
        }
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return false;
        }
        return holidays.stream().noneMatch(event -> event.getEventDate().equals(date));
    }

    private HomeworkResponse homeworkResponse(Homework item) {
        return new HomeworkResponse(item.getId(), item.getOffering().getId(), item.getTitle(), item.getDueAt(), item.getFileKey() != null);
    }
}
