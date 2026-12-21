package com.campus.erp.health;

import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.comms.CommsService;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Repository
interface HealthIncidentRepository extends JpaRepository<HealthIncident, Long> {
    List<HealthIncident> findBySchoolIdOrderByIdDesc(Long schoolId);
    List<HealthIncident> findByStudentIdOrderByIdDesc(Long studentId);
}

@Service
class HealthServiceBean {

    private final HealthIncidentRepository incidents;
    private final EmployeeRepository employees;
    private final AdmissionService admissionService;
    private final CommsService commsService;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    HealthServiceBean(
            HealthIncidentRepository incidents,
            EmployeeRepository employees,
            AdmissionService admissionService,
            CommsService commsService,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.incidents = incidents;
        this.employees = employees;
        this.admissionService = admissionService;
        this.commsService = commsService;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public IncidentResponse create(IncidentRequest request) {
        School school = access.requireSchool();
        Student student = entityManager.find(Student.class, request.studentId());
        if (student == null || !student.getSchool().getId().equals(school.getId())) {
            throw ApiException.notFound("Student not found");
        }
        HealthIncident incident = new HealthIncident();
        incident.setSchool(school);
        incident.setStudent(student);
        incident.setIncidentAt(request.incidentAt() == null ? OffsetDateTime.now() : request.incidentAt());
        incident.setDescription(request.description().trim());
        incident.setActionTaken(blank(request.actionTaken()));
        incident.setFollowUp(blank(request.followUp()));
        incident.setStatus("OPEN");
        incident.setRecordedBy(employees.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Employee not found")));
        incident.setParentsNotified(false);
        incidents.save(incident);
        if (request.notifyParents()) {
            String body = "Health incident for " + student.getName() + ": " + incident.getDescription();
            commsService.notifyLinkedParents(student, "Health alert", body);
            incident.setParentsNotified(true);
            entityManager.createNativeQuery("""
                            INSERT INTO safety_alerts (school_id, student_id, health_incident_id, kind, status, body, created_at)
                            VALUES (?, ?, ?, 'HEALTH', 'OPEN', ?, NOW())
                            """)
                    .setParameter(1, school.getId())
                    .setParameter(2, student.getId())
                    .setParameter(3, incident.getId())
                    .setParameter(4, body)
                    .executeUpdate();
        }
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "health_incident", incident.getId());
        return toResponse(incident);
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> list() {
        if (access.has("medical.write") || access.hasRole("NURSE") || access.hasRole("PRINCIPAL")) {
            return incidents.findBySchoolIdOrderByIdDesc(access.requireSchool().getId()).stream().map(this::toResponse).toList();
        }
        throw ApiException.notFound("Incident not found");
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> forStudent(Long studentId) {
        if (access.has("medical.read") && (access.has("medical.write") || access.hasRole("NURSE") || access.hasRole("PRINCIPAL"))) {
            Student student = entityManager.find(Student.class, studentId);
            if (student == null || !student.getSchool().getId().equals(access.requireSchool().getId())) {
                throw ApiException.notFound("Student not found");
            }
            return incidents.findByStudentIdOrderByIdDesc(studentId).stream().map(this::toResponse).toList();
        }
        Student student = admissionService.requireOwnChild(studentId);
        return incidents.findByStudentIdOrderByIdDesc(student.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional
    public IncidentResponse resolve(Long id) {
        HealthIncident incident = incidents.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Incident not found"));
        incident.setStatus("RESOLVED");
        return toResponse(incident);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard() {
        List<HealthIncident> rows = incidents.findBySchoolIdOrderByIdDesc(access.requireSchool().getId());
        long open = rows.stream().filter(item -> "OPEN".equals(item.getStatus())).count();
        long resolved = rows.stream().filter(item -> "RESOLVED".equals(item.getStatus())).count();
        return Map.of("openIncidents", open, "resolvedIncidents", resolved, "total", rows.size());
    }

    private IncidentResponse toResponse(HealthIncident incident) {
        return new IncidentResponse(
                incident.getId(),
                incident.getStudent().getId(),
                incident.getIncidentAt(),
                incident.getDescription(),
                incident.getActionTaken(),
                incident.getStatus(),
                incident.isParentsNotified());
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    record IncidentRequest(@NotNull Long studentId, OffsetDateTime incidentAt, @NotBlank String description, String actionTaken, String followUp, boolean notifyParents) {
    }

    record IncidentResponse(Long id, Long studentId, OffsetDateTime incidentAt, String description, String actionTaken, String status, boolean parentsNotified) {
    }
}

@RestController
@RequestMapping("/api/v1")
class HealthController {

    private final HealthServiceBean healthService;

    HealthController(HealthServiceBean healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/health/dashboard")
    @PreAuthorize("hasAuthority('medical.read')")
    public Map<String, Object> dashboard() {
        return healthService.dashboard();
    }

    @PostMapping("/health-incidents")
    @PreAuthorize("hasAuthority('medical.write')")
    public HealthServiceBean.IncidentResponse create(@Valid @RequestBody HealthServiceBean.IncidentRequest request) {
        return healthService.create(request);
    }

    @GetMapping("/health-incidents")
    @PreAuthorize("hasAuthority('medical.read')")
    public List<HealthServiceBean.IncidentResponse> list() {
        return healthService.list();
    }

    @GetMapping("/students/{id}/health-incidents")
    @PreAuthorize("hasAnyAuthority('medical.read','attendance.read')")
    public List<HealthServiceBean.IncidentResponse> forStudent(@PathVariable Long id) {
        return healthService.forStudent(id);
    }

    @PostMapping("/health-incidents/{id}/resolve")
    @PreAuthorize("hasAuthority('medical.write')")
    public HealthServiceBean.IncidentResponse resolve(@PathVariable Long id) {
        return healthService.resolve(id);
    }
}
