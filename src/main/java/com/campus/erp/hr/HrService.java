package com.campus.erp.hr;

import com.campus.erp.academic.Offering;
import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Enrollment;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.files.FileStore;
import com.campus.erp.hr.HrDtos.AttendanceRequest;
import com.campus.erp.hr.HrDtos.AttendanceResponse;
import com.campus.erp.hr.HrDtos.BalanceRequest;
import com.campus.erp.hr.HrDtos.BalanceResponse;
import com.campus.erp.hr.HrDtos.DecisionRequest;
import com.campus.erp.hr.HrDtos.DocumentResponse;
import com.campus.erp.hr.HrDtos.LeaveRequestBody;
import com.campus.erp.hr.HrDtos.LeaveResponse;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import com.campus.erp.teaching.AttendanceMark;
import com.campus.erp.teaching.AttendanceSession;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class HrService {

    private final LeaveRequestRepository requests;
    private final LeaveBalanceRepository balances;
    private final EmployeeDocumentRepository documents;
    private final StaffAttendanceRepository attendance;
    private final EmployeeRepository employees;
    private final AdmissionService admissionService;
    private final FileStore files;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public HrService(
            LeaveRequestRepository requests,
            LeaveBalanceRepository balances,
            EmployeeDocumentRepository documents,
            StaffAttendanceRepository attendance,
            EmployeeRepository employees,
            AdmissionService admissionService,
            FileStore files,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.requests = requests;
        this.balances = balances;
        this.documents = documents;
        this.attendance = attendance;
        this.employees = employees;
        this.admissionService = admissionService;
        this.files = files;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public LeaveResponse apply(LeaveRequestBody body) {
        if (body.fromDate().isAfter(body.toDate())) {
            throw ApiException.badRequest("Leave must end on or after it starts");
        }
        String type = body.leaveType() == null || body.leaveType().isBlank() ? "annual" : body.leaveType().trim().toLowerCase(Locale.ROOT);
        School school = access.requireSchool();
        LeaveRequest request = new LeaveRequest();
        request.setSchool(school);
        request.setLeaveType(type);
        request.setFromDate(body.fromDate());
        request.setToDate(body.toDate());
        request.setReason(body.reason().trim());
        request.setStatus("SUBMITTED");
        if (body.studentId() != null || access.hasRole("STUDENT") || access.hasRole("PARENT")) {
            Student student = admissionService.requireOwnChild(body.studentId());
            request.setStudent(student);
        } else {
            request.setEmployee(currentEmployee());
        }
        requests.save(request);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "leave_request", request.getId());
        return toLeave(request);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> list() {
        School school = access.requireSchool();
        return requests.findBySchoolIdOrderByIdDesc(school.getId()).stream()
                .filter(this::visible)
                .map(this::toLeave)
                .toList();
    }

    @Transactional
    public LeaveResponse recommend(Long id) {
        LeaveRequest request = visibleRequest(id);
        if (request.getStudent() == null || !"SUBMITTED".equals(request.getStatus())) {
            throw ApiException.badRequest("This leave cannot be recommended");
        }
        Employee me = currentEmployee();
        Enrollment enrollment = activeEnrollment(request.getStudent().getId());
        if (enrollment.getSection().getClassTeacher() == null || !enrollment.getSection().getClassTeacher().getId().equals(me.getId())) {
            throw ApiException.notFound("Leave request not found");
        }
        request.setStatus("RECOMMENDED");
        request.setRecommendedBy(me);
        return toLeave(request);
    }

    @Transactional
    public LeaveResponse decide(Long id, DecisionRequest body) {
        LeaveRequest request = visibleRequest(id);
        Employee me = currentEmployee();
        if (request.getStudent() != null) {
            if (!access.hasRole("PRINCIPAL") && !access.hasRole("VICE_PRINCIPAL")) {
                throw ApiException.notFound("Leave request not found");
            }
            if (!"RECOMMENDED".equals(request.getStatus())) {
                throw ApiException.badRequest("The class teacher recommends this leave first");
            }
        } else if (!managerOrPrincipal(request.getEmployee(), me)) {
            throw ApiException.notFound("Leave request not found");
        }
        request.setDecidedBy(me);
        request.setDecisionNote(body.note());
        if (!body.approved()) {
            request.setStatus("REJECTED");
            return toLeave(request);
        }
        if (request.getEmployee() != null) {
            debit(request);
        }
        request.setStatus("APPROVED");
        if (request.getStudent() != null) {
            storeStudentLeave(request, me);
        }
        auditService.record(request.getSchool().getId(), access.actor().getId(), "UPDATE", "leave_request", request.getId());
        return toLeave(request);
    }

    @Transactional
    public void saveBalance(BalanceRequest body) {
        Employee employee = employees.findById(body.employeeId())
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
        LeaveBalance balance = balances.findByEmployeeIdAndLeaveType(employee.getId(), body.leaveType().trim().toLowerCase(Locale.ROOT))
                .orElseGet(LeaveBalance::new);
        balance.setEmployee(employee);
        balance.setLeaveType(body.leaveType().trim().toLowerCase(Locale.ROOT));
        balance.setDaysRemaining(body.daysRemaining());
        balances.save(balance);
    }

    @Transactional(readOnly = true)
    public List<BalanceResponse> myBalances() {
        return balances.findByEmployeeId(currentEmployee().getId()).stream()
                .map(item -> new BalanceResponse(item.getLeaveType(), item.getDaysRemaining()))
                .toList();
    }

    @Transactional
    public void markStaff(AttendanceRequest body) {
        Employee employee = employees.findById(body.employeeId())
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
        String status = body.status().trim().toLowerCase(Locale.ROOT);
        if (!Set.of("present", "absent", "late", "leave").contains(status)) {
            throw ApiException.badRequest("Unknown attendance status");
        }
        StaffAttendance row = new StaffAttendance();
        row.setEmployee(employee);
        row.setSessionDate(body.sessionDate());
        row.setStatus(status);
        attendance.save(row);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> myAttendance() {
        return attendance.findByEmployeeIdOrderBySessionDateDesc(currentEmployee().getId()).stream()
                .map(item -> new AttendanceResponse(item.getSessionDate(), item.getStatus()))
                .toList();
    }

    @Transactional
    public DocumentResponse addDocument(Long employeeId, String docType, MultipartFile file) {
        Employee employee = employees.findById(employeeId)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
        EmployeeDocument document = new EmployeeDocument();
        document.setEmployee(employee);
        document.setDocType(docType.trim());
        document.setFileKey(files.save(file));
        documents.save(document);
        return new DocumentResponse(document.getId(), document.getDocType());
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> documents(Long employeeId) {
        Employee me = employees.findByUserId(access.actor().getId()).orElse(null);
        if (!access.has("hr.manage") && (me == null || !me.getId().equals(employeeId))) {
            throw ApiException.notFound("Employee not found");
        }
        Employee employee = employees.findById(employeeId)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
        return documents.findByEmployeeIdOrderByIdDesc(employee.getId()).stream()
                .map(item -> new DocumentResponse(item.getId(), item.getDocType()))
                .toList();
    }

    private void debit(LeaveRequest request) {
        balances.findByEmployeeIdAndLeaveType(request.getEmployee().getId(), request.getLeaveType()).ifPresent(balance -> {
            long days = ChronoUnit.DAYS.between(request.getFromDate(), request.getToDate()) + 1;
            BigDecimal next = balance.getDaysRemaining().subtract(BigDecimal.valueOf(days));
            if (next.signum() < 0) {
                throw ApiException.badRequest("Leave balance is not enough");
            }
            balance.setDaysRemaining(next);
        });
    }

    private void storeStudentLeave(LeaveRequest request, Employee takenBy) {
        List<Offering> offerings = entityManager.createQuery("""
                        select o from Offering o
                        where o.section.id = (
                            select e.section.id from Enrollment e
                            where e.student.id = :studentId and e.status = 'ACTIVE'
                        )
                        """, Offering.class)
                .setParameter("studentId", request.getStudent().getId())
                .setMaxResults(1)
                .getResultList();
        if (offerings.isEmpty()) {
            return;
        }
        Offering offering = offerings.get(0);
        for (LocalDate date = request.getFromDate(); !date.isAfter(request.getToDate()); date = date.plusDays(1)) {
            LocalDate day = date;
            AttendanceSession session = entityManager.createQuery("""
                            select s from AttendanceSession s
                            where s.offering.id = :offeringId and s.sessionDate = :date and s.period = 9
                            """, AttendanceSession.class)
                    .setParameter("offeringId", offering.getId())
                    .setParameter("date", day)
                    .getResultStream()
                    .findFirst()
                    .orElseGet(() -> {
                        AttendanceSession created = new AttendanceSession();
                        created.setOffering(offering);
                        created.setSessionDate(day);
                        created.setPeriod((short) 9);
                        created.setTakenBy(takenBy);
                        entityManager.persist(created);
                        entityManager.flush();
                        return created;
                    });
            AttendanceMark mark = new AttendanceMark();
            mark.setSessionId(session.getId());
            mark.setStudentId(request.getStudent().getId());
            mark.setStatus("leave");
            entityManager.merge(mark);
        }
    }

    private boolean visible(LeaveRequest request) {
        if (access.has("hr.manage") || access.hasRole("PRINCIPAL") || access.hasRole("VICE_PRINCIPAL")) {
            return true;
        }
        Employee me = employees.findByUserId(access.actor().getId()).orElse(null);
        if (request.getEmployee() != null && me != null) {
            if (request.getEmployee().getId().equals(me.getId())) {
                return true;
            }
            return request.getEmployee().getReportsTo() != null && request.getEmployee().getReportsTo().getId().equals(me.getId());
        }
        if (request.getStudent() != null && familyStudentIds().contains(request.getStudent().getId())) {
            return true;
        }
        if (request.getStudent() != null && me != null) {
            Enrollment enrollment = activeEnrollment(request.getStudent().getId());
            return enrollment.getSection().getClassTeacher() != null && enrollment.getSection().getClassTeacher().getId().equals(me.getId());
        }
        return false;
    }

    private LeaveRequest visibleRequest(Long id) {
        LeaveRequest request = requests.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Leave request not found"));
        if (!visible(request)) {
            throw ApiException.notFound("Leave request not found");
        }
        return request;
    }

    private boolean managerOrPrincipal(Employee employee, Employee me) {
        if (access.hasRole("PRINCIPAL") || access.hasRole("VICE_PRINCIPAL")) {
            return true;
        }
        return employee.getReportsTo() != null && employee.getReportsTo().getId().equals(me.getId());
    }

    private Set<Long> familyStudentIds() {
        Set<Long> ids = new HashSet<>();
        Long userId = access.actor().getId();
        ids.addAll(entityManager.createQuery("select s.id from Student s where s.user.id = :userId", Long.class)
                .setParameter("userId", userId).getResultList());
        ids.addAll(entityManager.createQuery("select sp.student.id from StudentParent sp where sp.parent.user.id = :userId", Long.class)
                .setParameter("userId", userId).getResultList());
        return ids;
    }

    private Enrollment activeEnrollment(Long studentId) {
        return entityManager.createQuery("""
                        select e from Enrollment e
                        where e.student.id = :studentId and e.status = 'ACTIVE'
                        """, Enrollment.class)
                .setParameter("studentId", studentId)
                .getResultStream()
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Student not found"));
    }

    private Employee currentEmployee() {
        return employees.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private LeaveResponse toLeave(LeaveRequest request) {
        Long studentId = request.getStudent() == null ? null : request.getStudent().getId();
        Long employeeId = request.getEmployee() == null ? null : request.getEmployee().getId();
        return new LeaveResponse(request.getId(), studentId, employeeId, request.getLeaveType(), request.getFromDate(), request.getToDate(), request.getReason(), request.getStatus());
    }
}
