package com.campus.erp.gate;

import com.campus.erp.admission.Parent;
import com.campus.erp.admission.Student;
import com.campus.erp.admission.StudentParent;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
public class GateService {

    private final VisitorRepository visitors;
    private final PickupAuthorizationRepository authorizations;
    private final GatePickupRepository pickups;
    private final ReceptionCallRepository calls;
    private final EmployeeRepository employees;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public GateService(
            VisitorRepository visitors,
            PickupAuthorizationRepository authorizations,
            GatePickupRepository pickups,
            ReceptionCallRepository calls,
            EmployeeRepository employees,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.visitors = visitors;
        this.authorizations = authorizations;
        this.pickups = pickups;
        this.calls = calls;
        this.employees = employees;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public VisitorResponse register(VisitorRequest request) {
        School school = access.requireSchool();
        Visitor visitor = new Visitor();
        visitor.setSchool(school);
        visitor.setName(request.name().trim());
        visitor.setPhone(blank(request.phone()));
        visitor.setAddress(blank(request.address()));
        visitor.setPurpose(request.purpose().trim());
        visitor.setHostName(blank(request.hostName()));
        if (request.hostEmployeeId() != null) {
            visitor.setHostEmployee(requireEmployee(request.hostEmployeeId()));
        }
        visitor.setIdDetail(blank(request.idDetail()));
        visitor.setPassNo(blank(request.passNo()));
        visitor.setInAt(OffsetDateTime.now());
        visitor.setStatus("IN");
        visitors.save(visitor);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "visitor", visitor.getId());
        return toVisitor(visitor);
    }

    @Transactional
    public VisitorResponse exit(Long id) {
        Visitor visitor = visitors.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Visitor not found"));
        visitor.setOutAt(OffsetDateTime.now());
        visitor.setStatus("OUT");
        return toVisitor(visitor);
    }

    @Transactional(readOnly = true)
    public List<VisitorResponse> list(String status) {
        School school = access.requireSchool();
        List<Visitor> rows = status == null || status.isBlank()
                ? visitors.findBySchoolIdOrderByIdDesc(school.getId())
                : visitors.findBySchoolIdAndStatusOrderByIdDesc(school.getId(), status.trim().toUpperCase());
        return rows.stream().map(this::toVisitor).toList();
    }

    @Transactional
    public AuthResponse authorize(AuthRequest request) {
        School school = access.requireSchool();
        if (!access.has("admissions.write") && !access.has("students.write") && !access.hasRole("RECEPTIONIST") && !access.has("classes.write")) {
            throw ApiException.notFound("Student not found");
        }
        Student student = requireStudent(request.studentId());
        PickupAuthorization auth = new PickupAuthorization();
        auth.setSchool(school);
        auth.setStudent(student);
        auth.setVisitorName(request.visitorName().trim());
        auth.setVisitorPhone(blank(request.visitorPhone()));
        auth.setValidOn(request.validOn() == null ? LocalDate.now() : request.validOn());
        auth.setCreatedBy(currentEmployee());
        authorizations.save(auth);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "pickup_authorization", auth.getId());
        return new AuthResponse(auth.getId(), student.getId(), auth.getVisitorName(), auth.getValidOn());
    }

    @Transactional
    public PickupResponse pickup(PickupRequest request) {
        School school = access.requireSchool();
        Student student = requireStudent(request.studentId());
        Employee me = currentEmployee();
        GatePickup pickup = new GatePickup();
        pickup.setSchool(school);
        pickup.setStudent(student);
        pickup.setVerifiedBy(me);
        pickup.setAt(OffsetDateTime.now());
        if (request.parentId() != null) {
            Parent parent = entityManager.find(Parent.class, request.parentId());
            boolean linked = entityManager.createQuery("""
                            select count(sp) from StudentParent sp
                            where sp.student.id = :studentId and sp.parent.id = :parentId
                            """, Long.class)
                    .setParameter("studentId", student.getId())
                    .setParameter("parentId", request.parentId())
                    .getSingleResult() > 0;
            if (parent == null || !linked) {
                throw ApiException.badRequest("That adult is not a linked guardian");
            }
            pickup.setParent(parent);
            pickup.setCollectorName(parent.getName());
        } else if (request.authorizationId() != null) {
            PickupAuthorization auth = authorizations.findByIdAndStudentIdAndValidOn(request.authorizationId(), student.getId(), LocalDate.now())
                    .orElseThrow(() -> ApiException.badRequest("No same-day authorization for this visitor"));
            pickup.setAuthorization(auth);
            pickup.setCollectorName(auth.getVisitorName());
        } else {
            throw ApiException.badRequest("Choose a linked guardian or a same-day authorization");
        }
        pickups.save(pickup);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "gate_pickup", pickup.getId());
        return new PickupResponse(pickup.getId(), student.getId(), pickup.getCollectorName(), pickup.getAt());
    }

    @Transactional(readOnly = true)
    public List<PickupResponse> pickupHistory() {
        return pickups.findBySchoolIdOrderByAtDesc(access.requireSchool().getId()).stream()
                .map(row -> new PickupResponse(row.getId(), row.getStudent().getId(), row.getCollectorName(), row.getAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> guardians(Long studentId) {
        requireStudent(studentId);
        return entityManager.createQuery("""
                        select sp from StudentParent sp where sp.student.id = :studentId
                        """, StudentParent.class)
                .setParameter("studentId", studentId)
                .getResultList()
                .stream()
                .map(link -> Map.<String, Object>of(
                        "parentId", link.getParent().getId(),
                        "name", link.getParent().getName(),
                        "relation", link.getRelation()))
                .toList();
    }

    @Transactional
    public CallResponse createCall(CallRequest request) {
        School school = access.requireSchool();
        ReceptionCall call = new ReceptionCall();
        call.setSchool(school);
        call.setCallerName(request.callerName().trim());
        call.setPhone(blank(request.phone()));
        call.setPurpose(request.purpose().trim());
        call.setFollowUpOn(request.followUpOn());
        if (request.assignedEmployeeId() != null) {
            call.setAssignedEmployee(requireEmployee(request.assignedEmployeeId()));
        }
        call.setStatus("OPEN");
        call.setNotes(blank(request.notes()));
        calls.save(call);
        return new CallResponse(call.getId(), call.getCallerName(), call.getPurpose(), call.getStatus(), call.getFollowUpOn());
    }

    @Transactional(readOnly = true)
    public List<CallResponse> listCalls() {
        return calls.findBySchoolIdOrderByIdDesc(access.requireSchool().getId()).stream()
                .map(call -> new CallResponse(call.getId(), call.getCallerName(), call.getPurpose(), call.getStatus(), call.getFollowUpOn()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard() {
        School school = access.requireSchool();
        long inNow = visitors.findBySchoolIdAndStatusOrderByIdDesc(school.getId(), "IN").size();
        long todayPickups = pickups.findBySchoolIdOrderByAtDesc(school.getId()).stream()
                .filter(row -> row.getAt().toLocalDate().equals(LocalDate.now()))
                .count();
        return Map.of(
                "currentVisitors", inNow,
                "todayPickups", todayPickups,
                "pendingExits", inNow);
    }

    private Student requireStudent(Long id) {
        Student student = entityManager.find(Student.class, id);
        if (student == null || !student.getSchool().getId().equals(access.requireSchool().getId())) {
            throw ApiException.notFound("Student not found");
        }
        return student;
    }

    private Employee requireEmployee(Long id) {
        return employees.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private Employee currentEmployee() {
        return employees.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private VisitorResponse toVisitor(Visitor visitor) {
        return new VisitorResponse(visitor.getId(), visitor.getName(), visitor.getPurpose(), visitor.getStatus(), visitor.getInAt(), visitor.getOutAt());
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record VisitorRequest(@NotBlank String name, String phone, String address, @NotBlank String purpose, String hostName, Long hostEmployeeId, String idDetail, String passNo) {
    }

    public record VisitorResponse(Long id, String name, String purpose, String status, OffsetDateTime inAt, OffsetDateTime outAt) {
    }

    public record AuthRequest(@NotNull Long studentId, @NotBlank String visitorName, String visitorPhone, LocalDate validOn) {
    }

    public record AuthResponse(Long id, Long studentId, String visitorName, LocalDate validOn) {
    }

    public record PickupRequest(@NotNull Long studentId, Long parentId, Long authorizationId) {
    }

    public record PickupResponse(Long id, Long studentId, String collectorName, OffsetDateTime at) {
    }

    public record CallRequest(@NotBlank String callerName, String phone, @NotBlank String purpose, LocalDate followUpOn, Long assignedEmployeeId, String notes) {
    }

    public record CallResponse(Long id, String callerName, String purpose, String status, LocalDate followUpOn) {
    }
}
