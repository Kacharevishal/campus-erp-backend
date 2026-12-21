package com.campus.erp.people;

import com.campus.erp.academic.Department;
import com.campus.erp.academic.DepartmentRepository;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.identity.RecordStatus;
import com.campus.erp.identity.Role;
import com.campus.erp.identity.RoleRepository;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.identity.UserRole;
import com.campus.erp.identity.UserRoleRepository;
import com.campus.erp.people.EmployeeDtos.CreateEmployeeRequest;
import com.campus.erp.people.EmployeeDtos.EmployeeResponse;
import com.campus.erp.people.EmployeeDtos.UpdateEmployeeRequest;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolRepository;
import com.campus.erp.security.AppUserDetails;
import com.campus.erp.security.CurrentUser;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class EmployeeService {

    private final EmployeeRepository employees;
    private final SchoolRepository schools;
    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final UserRoleRepository userRoles;
    private final PasswordEncoder passwordEncoder;
    private final TeacherRepository teachers;
    private final DepartmentRepository departments;
    private final AuditService auditService;
    private final CurrentUser currentUser;
    private final EntityManager entityManager;

    public EmployeeService(
            EmployeeRepository employees,
            SchoolRepository schools,
            UserAccountRepository users,
            RoleRepository roles,
            UserRoleRepository userRoles,
            PasswordEncoder passwordEncoder,
            TeacherRepository teachers,
            DepartmentRepository departments,
            AuditService auditService,
            CurrentUser currentUser,
            EntityManager entityManager) {
        this.employees = employees;
        this.schools = schools;
        this.users = users;
        this.roles = roles;
        this.userRoles = userRoles;
        this.passwordEncoder = passwordEncoder;
        this.teachers = teachers;
        this.departments = departments;
        this.auditService = auditService;
        this.currentUser = currentUser;
        this.entityManager = entityManager;
    }

    @Transactional
    public EmployeeResponse createForPlatformSchool(Long schoolId, CreateEmployeeRequest request) {
        AppUserDetails actor = currentUser.require();
        if (actor.getSchoolId() != null && !actor.getSchoolId().equals(schoolId)) {
            throw ApiException.notFound("School not found");
        }
        if (actor.getSchoolId() == null && !actor.getPermissions().contains("schools.manage")) {
            throw ApiException.notFound("School not found");
        }
        School school = schools.findById(schoolId).orElseThrow(() -> ApiException.notFound("School not found"));
        return create(school, actor, request);
    }

    @Transactional
    public EmployeeResponse createInOwnSchool(CreateEmployeeRequest request) {
        return create(requireOwnSchool(), currentUser.require(), request);
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> list(int page, int size) {
        Long schoolId = requireOwnSchool().getId();
        Page<Employee> result = employees.findBySchoolIdOrderByNameAsc(schoolId, pageOf(page, size));
        return new PageResponse<>(result.getContent().stream().map(this::toResponse).toList(), result.getTotalElements());
    }

    @Transactional
    public EmployeeResponse changeManager(Long employeeId, Long reportsToEmployeeId) {
        School school = requireOwnSchool();
        Employee employee = requireInSchool(employeeId, school.getId());
        String role = roleCode(employee);
        Employee manager = resolveManager(school, role, reportsToEmployeeId, false, null);
        if ("PRINCIPAL".equals(role)) {
            throw ApiException.badRequest("The principal has no manager");
        }
        assertChain(employee.getId(), manager);
        employee.setReportsTo(manager);
        employees.save(employee);
        auditService.record(school.getId(), currentUser.require().getId(), "UPDATE", "employee", employee.getId());
        return toResponse(employee);
    }

    @Transactional
    public EmployeeResponse update(Long employeeId, UpdateEmployeeRequest request) {
        School school = requireOwnSchool();
        Employee employee = requireInSchool(employeeId, school.getId());
        UserAccount user = employee.getUser();
        if (user == null) {
            throw ApiException.badRequest("This employee has no login account");
        }

        String roleCode = request.roleCode().trim().toUpperCase();
        if ("SUPER_ADMIN".equals(roleCode)) {
            throw ApiException.badRequest("Super Admin is not a school employee");
        }
        Role role = roles.findByCode(roleCode).orElseThrow(() -> ApiException.badRequest("Unknown role"));
        String currentRole = roleCode(employee);
        if ("PRINCIPAL".equals(roleCode) && !"PRINCIPAL".equals(currentRole)
                && !employees.findActivePrincipals(school.getId()).isEmpty()) {
            throw ApiException.badRequest("This school already has a principal");
        }

        String code = request.employeeCode().trim().toUpperCase();
        if (!code.equalsIgnoreCase(employee.getEmployeeCode())
                && employees.existsBySchoolIdAndEmployeeCodeIgnoreCase(school.getId(), code)) {
            throw ApiException.badRequest("Employee code is already used");
        }

        String email = request.email().trim().toLowerCase();
        if (!email.contains("@")) {
            throw ApiException.badRequest("Enter an email address");
        }
        boolean emailTaken = users.findByEmailIgnoreCase(email).stream()
                .anyMatch(other -> !other.getId().equals(user.getId())
                        && other.getSchool() != null
                        && school.getId().equals(other.getSchool().getId()));
        if (emailTaken) {
            throw ApiException.badRequest("Email is already used in this school");
        }

        Department department = request.departmentId() == null
                ? null
                : requireDepartment(request.departmentId(), school.getId());

        employee.setName(request.name().trim());
        employee.setEmployeeCode(code);
        employee.setPhone(blankToNull(request.phone()));
        employee.setDepartment(department);
        employee.setDesignation(blankToNull(request.designation()));
        employees.save(employee);

        user.setEmail(email);
        user.setPhone(blankToNull(request.phone()));
        if (request.password() != null && !request.password().isBlank()) {
            if (request.password().length() < 8) {
                throw ApiException.badRequest("Password must be at least 8 characters");
            }
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        users.save(user);

        List<UserRole> links = userRoles.findByUser_Id(user.getId());
        if (links.isEmpty()) {
            UserRole link = new UserRole();
            link.setUser(user);
            link.setRole(role);
            link.setSchool(school);
            userRoles.save(link);
        } else {
            UserRole primary = links.get(0);
            primary.setRole(role);
            primary.setSchool(school);
            userRoles.save(primary);
        }

        if (("TEACHER".equals(roleCode) || "CLASS_TEACHER".equals(roleCode)
                || "SPORTS_TEACHER".equals(roleCode) || "HOD".equals(roleCode))
                && teachers.findById(employee.getId()).isEmpty()) {
            Teacher teacher = new Teacher();
            teacher.setEmployee(employee);
            teachers.save(teacher);
        }

        auditService.record(school.getId(), currentUser.require().getId(), "UPDATE", "employee", employee.getId());
        return toResponse(employee);
    }

    private EmployeeResponse create(School school, AppUserDetails actor, CreateEmployeeRequest request) {
        String roleCode = request.roleCode().trim().toUpperCase();
        if ("SUPER_ADMIN".equals(roleCode)) {
            throw ApiException.badRequest("Super Admin is not a school employee");
        }
        Role role = roles.findByCode(roleCode).orElseThrow(() -> ApiException.badRequest("Unknown role"));
        String code = request.employeeCode().trim().toUpperCase();
        if (employees.existsBySchoolIdAndEmployeeCodeIgnoreCase(school.getId(), code)) {
            throw ApiException.badRequest("Employee code is already used");
        }
        String email = request.email().trim().toLowerCase();
        if (!email.contains("@")) {
            throw ApiException.badRequest("Enter an email address");
        }
        boolean emailTaken = users.findByEmailIgnoreCase(email).stream()
                .anyMatch(user -> user.getSchool() != null && school.getId().equals(user.getSchool().getId()));
        if (emailTaken) {
            throw ApiException.badRequest("Email is already used in this school");
        }
        if ("PRINCIPAL".equals(roleCode) && !employees.findActivePrincipals(school.getId()).isEmpty()) {
            throw ApiException.badRequest("This school already has a principal");
        }
        Department department = request.departmentId() == null ? null : requireDepartment(request.departmentId(), school.getId());
        Employee manager = resolveManager(school, roleCode, request.reportsToEmployeeId(), true, department);

        UserAccount user = new UserAccount();
        user.setSchool(school);
        user.setEmail(email);
        user.setPhone(blankToNull(request.phone()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(RecordStatus.ACTIVE);
        users.save(user);

        UserRole link = new UserRole();
        link.setUser(user);
        link.setRole(role);
        link.setSchool(school);
        userRoles.save(link);

        Employee employee = new Employee();
        employee.setSchool(school);
        employee.setUser(user);
        employee.setName(request.name().trim());
        employee.setEmployeeCode(code);
        employee.setPhone(blankToNull(request.phone()));
        employee.setStatus(RecordStatus.ACTIVE);
        String engagement = request.engagement() == null || request.engagement().isBlank()
                ? "PAYROLL"
                : request.engagement().trim().toUpperCase();
        if (!engagement.equals("PAYROLL") && !engagement.equals("VENDOR")) {
            throw ApiException.badRequest("Engagement must be PAYROLL or VENDOR");
        }
        if (engagement.equals("VENDOR") && request.vendorId() == null) {
            throw ApiException.badRequest("A vendor employee needs a vendor");
        }
        if (engagement.equals("PAYROLL") && request.vendorId() != null) {
            throw ApiException.badRequest("Payroll staff cannot link to a vendor");
        }
        if (request.vendorId() != null) {
            Long count = entityManager.createQuery("""
                            select count(v.id) from Vendor v
                            where v.id = :id and v.school.id = :schoolId
                            """, Long.class)
                    .setParameter("id", request.vendorId())
                    .setParameter("schoolId", school.getId())
                    .getSingleResult();
            if (count == 0) {
                throw ApiException.notFound("Vendor not found");
            }
        }
        employee.setEngagement(engagement);
        employee.setVendorId(request.vendorId());
        employee.setReportsTo(manager);
        employee.setDepartment(department);
        employee.setDesignation(blankToNull(request.designation()));
        employee.setJoiningDate(request.joiningDate());
        if (manager != null) {
            assertChain(null, manager);
        }
        employees.save(employee);
        if ("HOD".equals(roleCode) && department != null) {
            department.setHod(employee);
            departments.save(department);
        }
        if (roleCode.equals("TEACHER") || roleCode.equals("CLASS_TEACHER") || roleCode.equals("SPORTS_TEACHER") || roleCode.equals("HOD")) {
            Teacher teacher = new Teacher();
            teacher.setEmployee(employee);
            teacher.setQualification(blankToNull(request.qualification()));
            teachers.save(teacher);
        }
        auditService.record(school.getId(), actor.getId(), "CREATE", "employee", employee.getId());
        return toResponse(employee);
    }

    private Employee resolveManager(School school, String roleCode, Long reportsToEmployeeId, boolean defaultPrincipal, Department department) {
        if ("PRINCIPAL".equals(roleCode)) {
            if (reportsToEmployeeId != null) {
                throw ApiException.badRequest("The principal has no manager");
            }
            return null;
        }
        if (reportsToEmployeeId == null && defaultPrincipal) {
            if (department != null && department.getHod() != null && !"HOD".equals(roleCode)) {
                return department.getHod();
            }
            return principalOf(school.getId());
        }
        if (reportsToEmployeeId == null) {
            throw ApiException.badRequest("Choose a manager");
        }
        return requireInSchool(reportsToEmployeeId, school.getId());
    }

    private Employee principalOf(Long schoolId) {
        List<Employee> principals = employees.findActivePrincipals(schoolId);
        if (principals.isEmpty()) {
            throw ApiException.badRequest("Create the principal first");
        }
        return principals.get(0);
    }

    private void assertChain(Long employeeId, Employee manager) {
        if (manager == null) {
            return;
        }
        if (employeeId != null && employeeId.equals(manager.getId())) {
            throw ApiException.badRequest("An employee cannot report to themselves");
        }
        Set<Long> seen = new HashSet<>();
        Employee cursor = manager;
        while (cursor != null) {
            if (employeeId != null && employeeId.equals(cursor.getId())) {
                throw ApiException.badRequest("The reporting line would loop");
            }
            if (!seen.add(cursor.getId())) {
                throw ApiException.badRequest("The reporting line would loop");
            }
            cursor = cursor.getReportsTo();
        }
    }

    private Department requireDepartment(Long departmentId, Long schoolId) {
        return departments.findById(departmentId)
                .filter(department -> department.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Department not found"));
    }

    private Employee requireInSchool(Long employeeId, Long schoolId) {
        return employees.findById(employeeId)
                .filter(employee -> employee.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private School requireOwnSchool() {
        AppUserDetails actor = currentUser.require();
        if (actor.getSchoolId() == null) {
            throw ApiException.notFound("School not found");
        }
        return schools.findById(actor.getSchoolId()).orElseThrow(() -> ApiException.notFound("School not found"));
    }

    private String roleCode(Employee employee) {
        if (employee.getUser() == null) {
            return "";
        }
        List<String> codes = userRoles.findRoleCodes(employee.getUser().getId());
        return codes.isEmpty() ? "" : codes.get(0);
    }

    private EmployeeResponse toResponse(Employee employee) {
        Long managerId = employee.getReportsTo() == null ? null : employee.getReportsTo().getId();
        String email = employee.getUser() == null ? null : employee.getUser().getEmail();
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getEmployeeCode(),
                employee.getPhone(),
                email,
                roleCode(employee),
                managerId,
                employee.getEngagement(),
                employee.getDepartment() == null ? null : employee.getDepartment().getId(),
                employee.getVendorId());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Pageable pageOf(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(safePage, safeSize);
    }

    public record PageResponse<T>(List<T> items, long total) {
    }
}
