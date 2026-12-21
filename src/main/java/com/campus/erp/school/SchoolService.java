package com.campus.erp.school;

import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.identity.RecordStatus;
import com.campus.erp.security.AppUserDetails;
import com.campus.erp.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SchoolService {

    private final SchoolRepository schools;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    public SchoolService(SchoolRepository schools, AuditService auditService, CurrentUser currentUser) {
        this.schools = schools;
        this.auditService = auditService;
        this.currentUser = currentUser;
    }

    @Transactional
    public SchoolResponse create(CreateSchoolRequest request) {
        AppUserDetails actor = currentUser.require();
        String code = request.code().trim().toUpperCase();
        if (schools.existsByCodeIgnoreCase(code)) {
            throw ApiException.badRequest("School code is already used");
        }
        String timeZone = request.timeZone() == null || request.timeZone().isBlank()
                ? "Asia/Kolkata"
                : request.timeZone().trim();
        School school = new School();
        school.setName(request.name().trim());
        school.setCode(code);
        school.setLevel(request.level());
        school.setStatus(RecordStatus.ACTIVE);
        school.setTimeZone(timeZone);
        schools.save(school);
        auditService.record(school.getId(), actor.getId(), "CREATE", "school", school.getId());
        return toResponse(school);
    }

    @Transactional(readOnly = true)
    public List<SchoolResponse> list() {
        return schools.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SchoolResponse get(Long id) {
        AppUserDetails actor = currentUser.require();
        if (actor.getSchoolId() != null && !actor.getSchoolId().equals(id)) {
            throw ApiException.notFound("School not found");
        }
        if (actor.getSchoolId() == null && !actor.getPermissions().contains("schools.manage")) {
            throw ApiException.notFound("School not found");
        }
        return schools.findById(id).map(this::toResponse).orElseThrow(() -> ApiException.notFound("School not found"));
    }

    @Transactional
    public SchoolResponse update(Long id, UpdateSchoolRequest request) {
        AppUserDetails actor = currentUser.require();
        School school = schools.findById(id).orElseThrow(() -> ApiException.notFound("School not found"));
        String code = request.code().trim().toUpperCase();
        if (schools.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw ApiException.badRequest("School code is already used");
        }
        school.setName(request.name().trim());
        school.setCode(code);
        school.setLevel(request.level());
        school.setStatus(request.status());
        schools.save(school);
        auditService.record(school.getId(), actor.getId(), "UPDATE", "school", school.getId());
        return toResponse(school);
    }

    private SchoolResponse toResponse(School school) {
        return new SchoolResponse(
                school.getId(),
                school.getName(),
                school.getCode(),
                school.getLevel(),
                school.getStatus(),
                school.getTimeZone());
    }
}
