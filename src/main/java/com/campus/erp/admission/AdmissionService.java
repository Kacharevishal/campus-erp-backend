package com.campus.erp.admission;

import com.campus.erp.academic.AcademicYear;
import com.campus.erp.academic.AcademicYearRepository;
import com.campus.erp.academic.Section;
import com.campus.erp.academic.SectionRepository;
import com.campus.erp.admission.AdmissionDtos.ApplicationResponse;
import com.campus.erp.admission.AdmissionDtos.CloseYearRequest;
import com.campus.erp.admission.AdmissionDtos.CreateApplicationRequest;
import com.campus.erp.admission.AdmissionDtos.CreateEnquiryRequest;
import com.campus.erp.admission.AdmissionDtos.EmergencyResponse;
import com.campus.erp.admission.AdmissionDtos.EnrollRequest;
import com.campus.erp.admission.AdmissionDtos.EnquiryResponse;
import com.campus.erp.admission.AdmissionDtos.ParentLink;
import com.campus.erp.admission.AdmissionDtos.PromotionDecision;
import com.campus.erp.admission.AdmissionDtos.StudentResponse;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.files.FileStore;
import com.campus.erp.identity.RecordStatus;
import com.campus.erp.identity.RoleRepository;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.identity.UserRole;
import com.campus.erp.identity.UserRoleRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AdmissionService {

    private final EnquiryRepository enquiries;
    private final ApplicationRepository applications;
    private final StudentRepository students;
    private final GuardianRepository guardians;
    private final StudentParentRepository links;
    private final StudentDocumentRepository documents;
    private final EnrollmentRepository enrollments;
    private final AcademicYearRepository years;
    private final SectionRepository sections;
    private final UserAccountRepository users;
    private final UserRoleRepository userRoles;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final FileStore files;
    private final AuditService auditService;
    private final SchoolAccess access;

    public AdmissionService(
            EnquiryRepository enquiries,
            ApplicationRepository applications,
            StudentRepository students,
            GuardianRepository guardians,
            StudentParentRepository links,
            StudentDocumentRepository documents,
            EnrollmentRepository enrollments,
            AcademicYearRepository years,
            SectionRepository sections,
            UserAccountRepository users,
            UserRoleRepository userRoles,
            RoleRepository roles,
            PasswordEncoder passwordEncoder,
            FileStore files,
            AuditService auditService,
            SchoolAccess access) {
        this.enquiries = enquiries;
        this.applications = applications;
        this.students = students;
        this.guardians = guardians;
        this.links = links;
        this.documents = documents;
        this.enrollments = enrollments;
        this.years = years;
        this.sections = sections;
        this.users = users;
        this.userRoles = userRoles;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.files = files;
        this.auditService = auditService;
        this.access = access;
    }

    @Transactional
    public EnquiryResponse createEnquiry(CreateEnquiryRequest request) {
        School school = access.requireSchool();
        Enquiry enquiry = new Enquiry();
        enquiry.setSchool(school);
        enquiry.setApplicantName(request.applicantName().trim());
        enquiry.setPhone(blank(request.phone()));
        enquiry.setNotes(blank(request.notes()));
        enquiry.setStatus("OPEN");
        enquiries.save(enquiry);
        audit(school, "enquiry", enquiry.getId());
        return enquiryResponse(enquiry);
    }

    @Transactional(readOnly = true)
    public List<EnquiryResponse> listEnquiries() {
        return enquiries.findBySchoolIdOrderByCreatedAtDesc(access.requireSchool().getId()).stream().map(this::enquiryResponse).toList();
    }

    @Transactional
    public ApplicationResponse createApplication(CreateApplicationRequest request) {
        School school = access.requireSchool();
        Application application = new Application();
        application.setSchool(school);
        application.setApplicantName(request.applicantName().trim());
        application.setAcademicYear(requireYear(request.academicYearId(), school.getId()));
        application.setSection(requireSection(request.sectionId(), school.getId()));
        if (request.enquiryId() != null) {
            Enquiry enquiry = enquiries.findById(request.enquiryId())
                    .filter(item -> item.getSchool().getId().equals(school.getId()))
                    .orElseThrow(() -> ApiException.notFound("Enquiry not found"));
            application.setEnquiry(enquiry);
            enquiry.setStatus("CLOSED");
        }
        application.setStatus("SUBMITTED");
        applications.save(application);
        audit(school, "application", application.getId());
        return applicationResponse(application);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listApplications() {
        return applications.findBySchoolIdOrderByCreatedAtDesc(access.requireSchool().getId()).stream().map(this::applicationResponse).toList();
    }

    @Transactional
    public ApplicationResponse accept(Long id) {
        School school = access.requireSchool();
        if (!access.hasRole("PRINCIPAL")) {
            throw ApiException.notFound("Application not found");
        }
        Application application = requireApplication(id, school.getId());
        if (!"SUBMITTED".equals(application.getStatus())) {
            throw ApiException.badRequest("Only a submitted application can be accepted");
        }
        application.setStatus("ACCEPTED");
        audit(school, "application", application.getId());
        return applicationResponse(application);
    }

    @Transactional
    public StudentResponse enroll(Long applicationId, EnrollRequest request) {
        School school = access.requireSchool();
        Application application = requireApplication(applicationId, school.getId());
        if (!"ACCEPTED".equals(application.getStatus())) {
            throw ApiException.badRequest("Accept the application before enrollment");
        }
        if (request.parents() == null || request.parents().isEmpty()) {
            throw ApiException.badRequest("Link at least one parent");
        }
        if (application.getAcademicYear().getStatus() != AcademicYear.Status.ACTIVE) {
            throw ApiException.badRequest("Enroll into the active academic year");
        }
        String admissionNo = request.admissionNo().trim().toUpperCase(Locale.ROOT);
        if (students.existsBySchoolIdAndAdmissionNoIgnoreCase(school.getId(), admissionNo)) {
            throw ApiException.badRequest("Admission number is already used");
        }
        UserAccount studentUser = newUser(school, request.email(), request.phone(), request.password(), "STUDENT");
        Student student = new Student();
        student.setSchool(school);
        student.setUser(studentUser);
        student.setAdmissionNo(admissionNo);
        student.setName(application.getApplicantName());
        student.setWing("SCHOOL");
        student.setStatus("ACTIVE");
        student.setEmergencyContactName(blank(request.emergencyContactName()));
        student.setEmergencyContactPhone(blank(request.emergencyContactPhone()));
        students.save(student);
        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setSection(application.getSection());
        enrollment.setAcademicYear(application.getAcademicYear());
        enrollment.setStatus("ACTIVE");
        enrollments.save(enrollment);
        for (ParentLink link : request.parents()) {
            linkParent(school, student, link);
        }
        application.setStatus("ENROLLED");
        audit(school, "student", student.getId());
        return studentResponse(student, enrollment);
    }

    @Transactional
    public StudentDocument addApplicationDocument(Long applicationId, String docType, MultipartFile file) {
        School school = access.requireSchool();
        Application application = requireApplication(applicationId, school.getId());
        String key = files.save(file);
        StudentDocument document = new StudentDocument();
        document.setApplication(application);
        document.setDocType(docType == null || docType.isBlank() ? "PROOF" : docType.trim());
        document.setFileKey(key);
        documents.save(document);
        audit(school, "student_document", document.getId());
        return document;
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> listStudents() {
        School school = access.requireSchool();
        return students.findBySchoolIdOrderByNameAsc(school.getId()).stream().map(student -> {
            Enrollment enrollment = enrollments.findByStudentIdAndStatus(student.getId(), "ACTIVE").orElse(null);
            return studentResponse(student, enrollment);
        }).toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudent(Long id) {
        Student student = requireVisibleStudent(id);
        Enrollment enrollment = enrollments.findByStudentIdAndStatus(student.getId(), "ACTIVE").orElse(null);
        return studentResponse(student, enrollment);
    }

    @Transactional(readOnly = true)
    public EmergencyResponse emergency(Long id) {
        Student student = requireEmergency(id);
        return new EmergencyResponse(student.getEmergencyContactName(), student.getEmergencyContactPhone());
    }

    @Transactional
    public StudentResponse transfer(Long id, Long sectionId) {
        School school = access.requireSchool();
        Student student = requireStudentInSchool(id, school.getId());
        Enrollment enrollment = enrollments.findByStudentIdAndStatus(student.getId(), "ACTIVE")
                .orElseThrow(() -> ApiException.badRequest("The student has no active enrollment"));
        Section section = requireSection(sectionId, school.getId());
        enrollment.setSection(section);
        audit(school, "enrollment", enrollment.getId());
        return studentResponse(student, enrollment);
    }

    @Transactional
    public void updatePhoto(Long id, MultipartFile file) {
        Student student = requirePhotoStudent(id);
        String key = files.save(file);
        student.setPhotoFileKey(key);
        audit(student.getSchool(), "student", student.getId());
    }

    @Transactional
    public AcademicYear closeYear(Long yearId, CloseYearRequest request) {
        School school = access.requireSchool();
        AcademicYear year = requireYear(yearId, school.getId());
        if (year.getStatus() != AcademicYear.Status.ACTIVE) {
            throw ApiException.badRequest("Only the active year can be closed");
        }
        AcademicYear next = requireYear(request.nextYearId(), school.getId());
        if (next.getStatus() != AcademicYear.Status.PLANNED) {
            throw ApiException.badRequest("The next year must be planned");
        }
        List<Enrollment> active = enrollments.findByAcademicYearIdAndStatus(year.getId(), "ACTIVE");
        if (request.decisions().size() != active.size()) {
            throw ApiException.badRequest("Each active student needs a promotion decision");
        }
        Set<Long> expected = new HashSet<>();
        active.forEach(item -> expected.add(item.getStudent().getId()));
        Set<Long> given = new HashSet<>();
        for (PromotionDecision decision : request.decisions()) {
            if (!given.add(decision.studentId()) || !expected.contains(decision.studentId())) {
                throw ApiException.badRequest("Each active student needs a promotion decision");
            }
        }
        for (Enrollment enrollment : active) {
            PromotionDecision decision = request.decisions().stream()
                    .filter(item -> item.studentId().equals(enrollment.getStudent().getId()))
                    .findFirst()
                    .orElseThrow();
            applyDecision(school, next, enrollment, decision);
        }
        year.setStatus(AcademicYear.Status.CLOSED);
        next.setStatus(AcademicYear.Status.ACTIVE);
        audit(school, "academic_year", year.getId());
        return next;
    }

    public Student requireVisibleStudent(Long id) {
        if (access.has("students.read") || access.has("students.write") || access.has("attendance.mark")
                || access.has("marks.enter") || access.has("fees.collect") || access.has("fees.plan")) {
            return requireStudentInSchool(id, access.requireSchool().getId());
        }
        return requireOwnChild(id);
    }

    public Student requireOwnChild(Long studentId) {
        School school = access.requireSchool();
        if (access.hasRole("STUDENT")) {
            Student own = students.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Student not found"));
            if (studentId != null && !own.getId().equals(studentId)) {
                throw ApiException.notFound("Student not found");
            }
            return own;
        }
        if (access.hasRole("PARENT")) {
            if (studentId == null) {
                throw ApiException.badRequest("Choose a child");
            }
            Parent parent = guardians.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Student not found"));
            if (!links.existsByStudentIdAndParentId(studentId, parent.getId())) {
                throw ApiException.notFound("Student not found");
            }
            return requireStudentInSchool(studentId, school.getId());
        }
        throw ApiException.notFound("Student not found");
    }

    public List<Student> childrenOfCurrentParent() {
        Parent parent = guardians.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Student not found"));
        return links.findByParentId(parent.getId()).stream().map(StudentParent::getStudent).toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse currentStudent() {
        Student student = requireOwnChild(null);
        Enrollment enrollment = enrollments.findByStudentIdAndStatus(student.getId(), "ACTIVE").orElse(null);
        return studentResponse(student, enrollment);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> currentChildren() {
        return childrenOfCurrentParent().stream().map(student -> {
            Enrollment enrollment = enrollments.findByStudentIdAndStatus(student.getId(), "ACTIVE").orElse(null);
            return studentResponse(student, enrollment);
        }).toList();
    }

    @Transactional
    public void updateContact(String email, String phone) {
        if (!access.hasRole("STUDENT") && !access.hasRole("PARENT")) {
            throw ApiException.notFound("Profile not found");
        }
        UserAccount user = users.findById(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Profile not found"));
        if (email != null && !email.isBlank()) {
            String normalised = email.trim().toLowerCase(Locale.ROOT);
            if (!normalised.contains("@")) {
                throw ApiException.badRequest("Enter an email address");
            }
            boolean taken = users.findByEmailIgnoreCase(normalised).stream()
                    .anyMatch(other -> !other.getId().equals(user.getId())
                            && other.getSchool() != null
                            && user.getSchool() != null
                            && other.getSchool().getId().equals(user.getSchool().getId()));
            if (taken) {
                throw ApiException.badRequest("Email is already used in this school");
            }
            user.setEmail(normalised);
        }
        if (phone != null) {
            user.setPhone(blank(phone));
            if (access.hasRole("PARENT")) {
                guardians.findByUserId(user.getId()).ifPresent(parent -> parent.setPhone(blank(phone)));
            }
        }
        audit(user.getSchool(), "user", user.getId());
    }

    private void applyDecision(School school, AcademicYear next, Enrollment enrollment, PromotionDecision decision) {
        String outcome = decision.outcome().trim().toUpperCase(Locale.ROOT);
        Student student = enrollment.getStudent();
        if ("LEAVE".equals(outcome)) {
            enrollment.setStatus("LEFT");
            student.setStatus("LEFT");
            return;
        }
        Section section = enrollment.getSection();
        if ("NEXT".equals(outcome)) {
            if (decision.nextSectionId() == null) {
                throw ApiException.badRequest("Choose the next section");
            }
            section = requireSection(decision.nextSectionId(), school.getId());
            enrollment.setStatus("PROMOTED");
        } else if ("REPEAT".equals(outcome)) {
            enrollment.setStatus("REPEATED");
        } else {
            throw ApiException.badRequest("Outcome must be NEXT, REPEAT, or LEAVE");
        }
        Enrollment nextEnrollment = new Enrollment();
        nextEnrollment.setStudent(student);
        nextEnrollment.setSection(section);
        nextEnrollment.setAcademicYear(next);
        nextEnrollment.setStatus("ACTIVE");
        enrollments.save(nextEnrollment);
    }

    private void linkParent(School school, Student student, ParentLink request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Parent parent = guardians.findBySchoolAndEmail(school.getId(), email).orElse(null);
        if (parent == null && request.phone() != null && !request.phone().isBlank()) {
            parent = guardians.findBySchoolAndPhone(school.getId(), request.phone().trim()).orElse(null);
        }
        if (parent == null) {
            if (request.password() == null || request.password().length() < 8) {
                throw ApiException.badRequest("A new parent needs a password of at least 8 characters");
            }
            UserAccount user = newUser(school, email, request.phone(), request.password(), "PARENT");
            parent = new Parent();
            parent.setSchool(school);
            parent.setUser(user);
            parent.setName(request.name().trim());
            parent.setPhone(blank(request.phone()));
            guardians.save(parent);
        }
        if (links.existsByStudentIdAndParentId(student.getId(), parent.getId())) {
            return;
        }
        StudentParent link = new StudentParent();
        link.setStudent(student);
        link.setParent(parent);
        link.setRelation(request.relation().trim());
        link.setPrimaryGuardian(Boolean.TRUE.equals(request.primary()));
        links.save(link);
    }

    private UserAccount newUser(School school, String email, String phone, String password, String roleCode) {
        String normalised = email.trim().toLowerCase(Locale.ROOT);
        if (!normalised.contains("@")) {
            throw ApiException.badRequest("Enter an email address");
        }
        boolean taken = users.findByEmailIgnoreCase(normalised).stream()
                .anyMatch(user -> user.getSchool() != null && school.getId().equals(user.getSchool().getId()));
        if (taken) {
            throw ApiException.badRequest("Email is already used in this school");
        }
        UserAccount user = new UserAccount();
        user.setSchool(school);
        user.setEmail(normalised);
        user.setPhone(blank(phone));
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setStatus(RecordStatus.ACTIVE);
        users.save(user);
        UserRole link = new UserRole();
        link.setUser(user);
        link.setRole(roles.findByCode(roleCode).orElseThrow(() -> ApiException.badRequest("Unknown role")));
        link.setSchool(school);
        userRoles.save(link);
        return user;
    }

    private Student requireEmergency(Long id) {
        if (access.has("students.read") || access.has("medical.read")) {
            return requireStudentInSchool(id, access.requireSchool().getId());
        }
        return requireOwnChild(id);
    }

    private Student requirePhotoStudent(Long id) {
        if (access.has("students.write")) {
            return requireStudentInSchool(id, access.requireSchool().getId());
        }
        return requireOwnChild(id);
    }

    private Student requireStudentInSchool(Long id, Long schoolId) {
        return students.findById(id)
                .filter(student -> student.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Student not found"));
    }

    private Application requireApplication(Long id, Long schoolId) {
        return applications.findById(id)
                .filter(application -> application.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Application not found"));
    }

    private AcademicYear requireYear(Long id, Long schoolId) {
        return years.findById(id)
                .filter(year -> year.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Academic year not found"));
    }

    private Section requireSection(Long id, Long schoolId) {
        return sections.findById(id)
                .filter(section -> section.getSchoolClass().getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Section not found"));
    }

    private void audit(School school, String type, Long id) {
        auditService.record(school.getId(), access.actor().getId(), "CREATE", type, id);
    }

    private EnquiryResponse enquiryResponse(Enquiry enquiry) {
        return new EnquiryResponse(enquiry.getId(), enquiry.getApplicantName(), enquiry.getPhone(), enquiry.getNotes(), enquiry.getStatus());
    }

    private ApplicationResponse applicationResponse(Application application) {
        return new ApplicationResponse(application.getId(), application.getApplicantName(), application.getAcademicYear().getId(), application.getSection().getId(), application.getStatus());
    }

    private StudentResponse studentResponse(Student student, Enrollment enrollment) {
        Long sectionId = enrollment == null ? null : enrollment.getSection().getId();
        String sectionName = enrollment == null ? null : enrollment.getSection().getSchoolClass().getName() + " " + enrollment.getSection().getName();
        return new StudentResponse(student.getId(), student.getName(), student.getAdmissionNo(), student.getStatus(), sectionId, sectionName);
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
