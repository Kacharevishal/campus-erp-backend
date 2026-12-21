package com.campus.erp.academic;

import com.campus.erp.academic.OfficeDtos.AttendanceLine;
import com.campus.erp.academic.OfficeDtos.CourseEnrollmentRequest;
import com.campus.erp.academic.OfficeDtos.DepartmentResponse;
import com.campus.erp.academic.OfficeDtos.LessonRequest;
import com.campus.erp.academic.OfficeDtos.LessonResponse;
import com.campus.erp.academic.OfficeDtos.ProgramRequest;
import com.campus.erp.academic.OfficeDtos.ProgramResponse;
import com.campus.erp.academic.OfficeDtos.ResultLine;
import com.campus.erp.academic.OfficeDtos.SectionOverview;
import com.campus.erp.academic.OfficeDtos.SemesterRequest;
import com.campus.erp.academic.OfficeDtos.SemesterResponse;
import com.campus.erp.academic.OfficeDtos.StudentLine;
import com.campus.erp.academic.OfficeDtos.SubjectPlacement;
import com.campus.erp.admission.Enrollment;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import com.campus.erp.teaching.Assessment;
import com.campus.erp.teaching.AttendanceMark;
import com.campus.erp.teaching.AttendanceSession;
import com.campus.erp.teaching.Score;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OfficeService {

    private final DepartmentRepository departments;
    private final ProgramRepository programs;
    private final SemesterRepository semesters;
    private final LessonPlanRepository lessons;
    private final CourseEnrollmentRepository courseEnrollments;
    private final SectionRepository sections;
    private final SubjectRepository subjects;
    private final OfferingRepository offerings;
    private final AcademicYearRepository years;
    private final EmployeeRepository employees;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public OfficeService(
            DepartmentRepository departments,
            ProgramRepository programs,
            SemesterRepository semesters,
            LessonPlanRepository lessons,
            CourseEnrollmentRepository courseEnrollments,
            SectionRepository sections,
            SubjectRepository subjects,
            OfferingRepository offerings,
            AcademicYearRepository years,
            EmployeeRepository employees,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.departments = departments;
        this.programs = programs;
        this.semesters = semesters;
        this.lessons = lessons;
        this.courseEnrollments = courseEnrollments;
        this.sections = sections;
        this.subjects = subjects;
        this.offerings = offerings;
        this.years = years;
        this.employees = employees;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public DepartmentResponse createDepartment(String name) {
        School school = access.requireSchool();
        Department department = new Department();
        department.setSchool(school);
        department.setName(name.trim());
        departments.save(department);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "department", department.getId());
        return toDepartment(department);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments() {
        return departments.findBySchoolIdOrderByNameAsc(access.requireSchool().getId()).stream().map(this::toDepartment).toList();
    }

    @Transactional
    public DepartmentResponse assignHod(Long departmentId, Long employeeId) {
        Department department = requireDepartment(departmentId);
        Employee employee = requireEmployee(employeeId, department.getSchool().getId());
        department.setHod(employee);
        auditService.record(department.getSchool().getId(), access.actor().getId(), "UPDATE", "department", department.getId());
        return toDepartment(department);
    }

    @Transactional(readOnly = true)
    public List<ResultLine> departmentResults(Long departmentId) {
        Department department = requireDepartment(departmentId);
        Employee me = currentEmployee();
        boolean hod = department.getHod() != null && department.getHod().getId().equals(me.getId());
        if (!hod && !access.hasRole("PRINCIPAL")) {
            throw ApiException.notFound("Department not found");
        }
        List<Assessment> assessments = entityManager.createQuery("""
                        select a from Assessment a
                        where a.offering.subject.department.id = :departmentId
                          and a.status = 'RELEASED'
                        """, Assessment.class)
                .setParameter("departmentId", department.getId())
                .getResultList();
        return assessments.stream().flatMap(assessment -> scores(assessment).stream()).toList();
    }

    @Transactional
    public ProgramResponse createProgram(ProgramRequest request) {
        Department department = requireDepartment(request.departmentId());
        Program program = new Program();
        program.setDepartment(department);
        program.setName(request.name().trim());
        programs.save(program);
        auditService.record(department.getSchool().getId(), access.actor().getId(), "CREATE", "program", program.getId());
        return new ProgramResponse(program.getId(), department.getId(), program.getName());
    }

    @Transactional(readOnly = true)
    public List<ProgramResponse> listPrograms() {
        return programs.findByDepartment_School_IdOrderByNameAsc(access.requireSchool().getId()).stream()
                .map(item -> new ProgramResponse(item.getId(), item.getDepartment().getId(), item.getName()))
                .toList();
    }

    @Transactional
    public SemesterResponse createSemester(SemesterRequest request) {
        School school = access.requireSchool();
        Program program = programs.findById(request.programId())
                .filter(item -> item.getDepartment().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Program not found"));
        AcademicYear year = years.findById(request.academicYearId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Academic year not found"));
        if (!request.startDate().isBefore(request.endDate())) {
            throw ApiException.badRequest("The semester must end after it starts");
        }
        Semester semester = new Semester();
        semester.setProgram(program);
        semester.setAcademicYear(year);
        semester.setNumber(request.number());
        semester.setStartDate(request.startDate());
        semester.setEndDate(request.endDate());
        semesters.save(semester);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "semester", semester.getId());
        return new SemesterResponse(semester.getId(), program.getId(), semester.getNumber(), semester.getStartDate(), semester.getEndDate());
    }

    @Transactional
    public Subject placeSubject(Long subjectId, SubjectPlacement request) {
        Subject subject = subjects.findById(subjectId)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        subject.setDepartment(requireDepartment(request.departmentId()));
        if (request.credits() != null) {
            subject.setCredits(request.credits());
        }
        return subject;
    }

    @Transactional
    public Offering assignSemester(Long offeringId, Long semesterId) {
        School school = access.requireSchool();
        Offering offering = offerings.findById(offeringId)
                .filter(item -> item.getAcademicYear().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Offering not found"));
        Semester semester = semesters.findById(semesterId)
                .filter(item -> item.getProgram().getDepartment().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Semester not found"));
        if (!semester.getAcademicYear().getId().equals(offering.getAcademicYear().getId())) {
            throw ApiException.badRequest("The semester belongs to another academic year");
        }
        offering.setSemester(semester);
        return offering;
    }

    @Transactional
    public void assignStudentSemester(Long studentId, Long semesterId) {
        School school = access.requireSchool();
        Semester semester = semesters.findById(semesterId)
                .filter(item -> item.getProgram().getDepartment().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Semester not found"));
        Enrollment enrollment = entityManager.createQuery("""
                        select e from Enrollment e
                        where e.student.id = :studentId and e.status = 'ACTIVE' and e.student.school.id = :schoolId
                        """, Enrollment.class)
                .setParameter("studentId", studentId)
                .setParameter("schoolId", school.getId())
                .getResultStream()
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        enrollment.setSemester(semester);
    }

    @Transactional
    public CourseEnrollment enrollCourse(CourseEnrollmentRequest request) {
        School school = access.requireSchool();
        Student student = entityManager.find(Student.class, request.studentId());
        Offering offering = offerings.findById(request.offeringId()).orElse(null);
        if (student == null || offering == null
                || !student.getSchool().getId().equals(school.getId())
                || !offering.getAcademicYear().getSchool().getId().equals(school.getId())
                || offering.getSemester() == null) {
            throw ApiException.notFound("Offering not found");
        }
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student);
        enrollment.setOffering(offering);
        enrollment.setStatus("ACTIVE");
        courseEnrollments.save(enrollment);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "course_enrollment", enrollment.getId());
        return enrollment;
    }

    @Transactional
    public LessonResponse submitLesson(LessonRequest request) {
        Employee employee = currentEmployee();
        LessonPlan plan = new LessonPlan();
        plan.setEmployee(employee);
        plan.setTitle(request.title().trim());
        plan.setBody(request.body());
        plan.setStatus("SUBMITTED");
        lessons.save(plan);
        auditService.record(employee.getSchool().getId(), access.actor().getId(), "CREATE", "lesson_plan", plan.getId());
        return toLesson(plan);
    }

    @Transactional(readOnly = true)
    public List<LessonResponse> listLessons() {
        Employee me = currentEmployee();
        return lessons.findByEmployee_School_IdOrderByIdDesc(me.getSchool().getId()).stream()
                .filter(plan -> plan.getEmployee().getId().equals(me.getId())
                        || (plan.getEmployee().getReportsTo() != null && plan.getEmployee().getReportsTo().getId().equals(me.getId())))
                .map(this::toLesson)
                .toList();
    }

    @Transactional
    public LessonResponse reviewLesson(Long id) {
        Employee me = currentEmployee();
        LessonPlan plan = lessons.findById(id)
                .filter(item -> item.getEmployee().getSchool().getId().equals(me.getSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Lesson plan not found"));
        if (plan.getEmployee().getReportsTo() == null || !plan.getEmployee().getReportsTo().getId().equals(me.getId())) {
            throw ApiException.notFound("Lesson plan not found");
        }
        plan.setStatus("REVIEWED");
        auditService.record(me.getSchool().getId(), access.actor().getId(), "UPDATE", "lesson_plan", plan.getId());
        return toLesson(plan);
    }

    @Transactional(readOnly = true)
    public SectionOverview sectionOverview(Long sectionId) {
        School school = access.requireSchool();
        Section section = sections.findById(sectionId)
                .filter(item -> item.getSchoolClass().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Section not found"));
        Employee me = currentEmployee();
        boolean mine = section.getClassTeacher() != null && section.getClassTeacher().getId().equals(me.getId());
        if (!mine && !access.has("classes.write")) {
            throw ApiException.notFound("Section not found");
        }
        List<Enrollment> enrollments = entityManager.createQuery("""
                        select e from Enrollment e
                        where e.section.id = :sectionId and e.status = 'ACTIVE'
                        """, Enrollment.class)
                .setParameter("sectionId", section.getId())
                .getResultList();
        List<StudentLine> students = enrollments.stream()
                .map(item -> new StudentLine(item.getStudent().getId(), item.getStudent().getName(), item.getStudent().getAdmissionNo()))
                .toList();
        List<Assessment> assessments = entityManager.createQuery("""
                        select a from Assessment a
                        where a.offering.section.id = :sectionId and a.status = 'RELEASED'
                        """, Assessment.class)
                .setParameter("sectionId", section.getId())
                .getResultList();
        List<ResultLine> results = assessments.stream().flatMap(assessment -> scores(assessment).stream()).toList();
        List<AttendanceSession> sessions = entityManager.createQuery("""
                        select s from AttendanceSession s
                        where s.offering.section.id = :sectionId
                        """, AttendanceSession.class)
                .setParameter("sectionId", section.getId())
                .getResultList();
        List<AttendanceLine> attendance = sessions.stream().flatMap(session -> marks(session).stream()).toList();
        return new SectionOverview(section.getId(), section.getSchoolClass().getName() + " " + section.getName(), students, results, attendance);
    }

    private List<ResultLine> scores(Assessment assessment) {
        return entityManager.createQuery("select s from Score s where s.assessmentId = :id", Score.class)
                .setParameter("id", assessment.getId())
                .getResultList()
                .stream()
                .map(score -> new ResultLine(score.getStudentId(), assessment.getOffering().getSubject().getName(), assessment.getName(), score.getMarks(), assessment.getMaxMarks()))
                .toList();
    }

    private List<AttendanceLine> marks(AttendanceSession session) {
        return entityManager.createQuery("select m from AttendanceMark m where m.sessionId = :id", AttendanceMark.class)
                .setParameter("id", session.getId())
                .getResultList()
                .stream()
                .map(mark -> new AttendanceLine(mark.getStudentId(), session.getOffering().getSubject().getName(), session.getSessionDate(), mark.getStatus()))
                .toList();
    }

    private Department requireDepartment(Long id) {
        School school = access.requireSchool();
        return departments.findById(id)
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Department not found"));
    }

    private Employee requireEmployee(Long id, Long schoolId) {
        return employees.findById(id)
                .filter(item -> item.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private Employee currentEmployee() {
        return employees.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private DepartmentResponse toDepartment(Department department) {
        Long hodId = department.getHod() == null ? null : department.getHod().getId();
        String hodName = department.getHod() == null ? null : department.getHod().getName();
        return new DepartmentResponse(department.getId(), department.getName(), hodId, hodName);
    }

    private LessonResponse toLesson(LessonPlan plan) {
        return new LessonResponse(plan.getId(), plan.getEmployee().getId(), plan.getEmployee().getName(), plan.getTitle(), plan.getStatus());
    }
}
