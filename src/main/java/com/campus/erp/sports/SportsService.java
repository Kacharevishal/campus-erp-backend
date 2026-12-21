package com.campus.erp.sports;

import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class SportsService {

    private final SportsEventRepository events;
    private final SportsResultRepository results;
    private final AdmissionService admissionService;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public SportsService(SportsEventRepository events, SportsResultRepository results, AdmissionService admissionService, AuditService auditService, SchoolAccess access, EntityManager entityManager) {
        this.events = events;
        this.results = results;
        this.admissionService = admissionService;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public EventResponse create(EventRequest request) {
        requireSports();
        School school = access.requireSchool();
        SportsEvent event = new SportsEvent();
        event.setSchool(school);
        event.setName(request.name().trim());
        event.setEventDate(request.eventDate());
        events.save(event);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "sports_event", event.getId());
        return new EventResponse(event.getId(), event.getName(), event.getEventDate());
    }

    @Transactional(readOnly = true)
    public List<EventResponse> list() {
        requireSports();
        return events.findBySchoolIdOrderByEventDateDesc(access.requireSchool().getId()).stream()
                .map(event -> new EventResponse(event.getId(), event.getName(), event.getEventDate()))
                .toList();
    }

    @Transactional
    public void record(Long eventId, ResultRequest request) {
        requireSports();
        School school = access.requireSchool();
        SportsEvent event = events.findById(eventId)
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Sports event not found"));
        Student student = entityManager.find(Student.class, request.studentId());
        if (student == null || !student.getSchool().getId().equals(school.getId())) {
            throw ApiException.notFound("Student not found");
        }
        SportsResult result = new SportsResult();
        result.setEvent(event);
        result.setStudent(student);
        result.setResult(request.result().trim());
        results.save(result);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "sports_result", result.getId());
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> history(Long studentId) {
        Student student;
        if (access.hasRole("SPORTS_TEACHER") || access.has("classes.write")) {
            student = entityManager.find(Student.class, studentId);
            if (student == null || !student.getSchool().getId().equals(access.requireSchool().getId())) {
                throw ApiException.notFound("Student not found");
            }
        } else {
            student = admissionService.requireOwnChild(studentId);
        }
        return results.findByStudentIdOrderByIdDesc(student.getId()).stream()
                .map(item -> new ResultResponse(item.getEvent().getName(), item.getResult()))
                .toList();
    }

    private void requireSports() {
        if (!access.hasRole("SPORTS_TEACHER") && !access.has("classes.write")) {
            throw ApiException.notFound("Sports event not found");
        }
    }

    public record EventRequest(@NotBlank String name, @NotNull LocalDate eventDate) {
    }

    public record ResultRequest(@NotNull Long studentId, @NotBlank String result) {
    }

    public record EventResponse(Long id, String name, LocalDate eventDate) {
    }

    public record ResultResponse(String event, String result) {
    }
}
