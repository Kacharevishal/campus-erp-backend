package com.campus.erp.academic;

import com.campus.erp.academic.AcademicDtos.ClassResponse;
import com.campus.erp.academic.AcademicDtos.CreateClassRequest;
import com.campus.erp.academic.AcademicDtos.CreateOfferingRequest;
import com.campus.erp.academic.AcademicDtos.CreateSectionRequest;
import com.campus.erp.academic.AcademicDtos.CreateSlotRequest;
import com.campus.erp.academic.AcademicDtos.CreateSubjectRequest;
import com.campus.erp.academic.AcademicDtos.CreateYearRequest;
import com.campus.erp.academic.AcademicDtos.OfferingResponse;
import com.campus.erp.academic.AcademicDtos.SectionResponse;
import com.campus.erp.academic.AcademicDtos.SlotResponse;
import com.campus.erp.academic.AcademicDtos.SubjectResponse;
import com.campus.erp.academic.AcademicDtos.YearResponse;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolRepository;
import com.campus.erp.security.AppUserDetails;
import com.campus.erp.security.CurrentUser;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AcademicService {

    private final AcademicYearRepository years;
    private final SchoolClassRepository classes;
    private final SectionRepository sections;
    private final SubjectRepository subjects;
    private final OfferingRepository offerings;
    private final TimetableSlotRepository slots;
    private final EmployeeRepository employees;
    private final SchoolRepository schools;
    private final AuditService auditService;
    private final CurrentUser currentUser;
    private final EntityManager entityManager;

    public AcademicService(
            AcademicYearRepository years,
            SchoolClassRepository classes,
            SectionRepository sections,
            SubjectRepository subjects,
            OfferingRepository offerings,
            TimetableSlotRepository slots,
            EmployeeRepository employees,
            SchoolRepository schools,
            AuditService auditService,
            CurrentUser currentUser,
            EntityManager entityManager) {
        this.years = years;
        this.classes = classes;
        this.sections = sections;
        this.subjects = subjects;
        this.offerings = offerings;
        this.slots = slots;
        this.employees = employees;
        this.schools = schools;
        this.auditService = auditService;
        this.currentUser = currentUser;
        this.entityManager = entityManager;
    }

    @Transactional
    public YearResponse createYear(CreateYearRequest request) {
        School school = requireSchool();
        if (!request.startDate().isBefore(request.endDate())) {
            throw ApiException.badRequest("The year must end after it starts");
        }
        if (years.existsBySchoolIdAndNameIgnoreCase(school.getId(), request.name().trim())) {
            throw ApiException.badRequest("Academic year name is already used");
        }
        AcademicYear year = new AcademicYear();
        year.setSchool(school);
        year.setName(request.name().trim());
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());
        year.setStatus(AcademicYear.Status.PLANNED);
        years.save(year);
        audit(school, "CREATE", "academic_year", year.getId());
        return yearResponse(year);
    }

    @Transactional
    public YearResponse updateYear(Long id, CreateYearRequest request) {
        School school = requireSchool();
        AcademicYear year = requireYear(id, school.getId());
        if (!request.startDate().isBefore(request.endDate())) {
            throw ApiException.badRequest("The year must end after it starts");
        }
        String name = request.name().trim();
        if (!name.equalsIgnoreCase(year.getName()) && years.existsBySchoolIdAndNameIgnoreCase(school.getId(), name)) {
            throw ApiException.badRequest("Academic year name is already used");
        }
        year.setName(name);
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());
        years.save(year);
        audit(school, "UPDATE", "academic_year", year.getId());
        return yearResponse(year);
    }

    @Transactional
    public YearResponse activateYear(Long id) {
        School school = requireSchool();
        AcademicYear year = requireYear(id, school.getId());
        for (AcademicYear other : years.findBySchoolIdAndStatus(school.getId(), AcademicYear.Status.ACTIVE)) {
            if (!other.getId().equals(year.getId())) {
                long activeStudents = entityManager.createQuery(
                                "select count(e) from Enrollment e where e.academicYear.id = :yearId and e.status = 'ACTIVE'",
                                Long.class)
                        .setParameter("yearId", other.getId())
                        .getSingleResult();
                if (activeStudents > 0) {
                    throw ApiException.badRequest("Close the year with a promotion decision for each student");
                }
                other.setStatus(AcademicYear.Status.CLOSED);
            }
        }
        year.setStatus(AcademicYear.Status.ACTIVE);
        years.save(year);
        audit(school, "UPDATE", "academic_year", year.getId());
        return yearResponse(year);
    }

    @Transactional(readOnly = true)
    public PageResponse<YearResponse> listYears(int page, int size) {
        Page<AcademicYear> result = years.findBySchoolIdOrderByStartDateDesc(requireSchool().getId(), pageOf(page, size));
        return new PageResponse<>(result.getContent().stream().map(this::yearResponse).toList(), result.getTotalElements());
    }

    @Transactional
    public ClassResponse createClass(CreateClassRequest request) {
        School school = requireSchool();
        if (classes.existsBySchoolIdAndNameIgnoreCase(school.getId(), request.name().trim())) {
            throw ApiException.badRequest("Class name is already used");
        }
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setSchool(school);
        schoolClass.setName(request.name().trim());
        schoolClass.setSequence(request.sequence());
        classes.save(schoolClass);
        audit(school, "CREATE", "class", schoolClass.getId());
        return new ClassResponse(schoolClass.getId(), schoolClass.getName(), schoolClass.getSequence());
    }

    @Transactional
    public ClassResponse updateClass(Long id, CreateClassRequest request) {
        School school = requireSchool();
        SchoolClass schoolClass = requireClass(id, school.getId());
        String name = request.name().trim();
        if (!name.equalsIgnoreCase(schoolClass.getName()) && classes.existsBySchoolIdAndNameIgnoreCase(school.getId(), name)) {
            throw ApiException.badRequest("Class name is already used");
        }
        schoolClass.setName(name);
        schoolClass.setSequence(request.sequence());
        classes.save(schoolClass);
        audit(school, "UPDATE", "class", schoolClass.getId());
        return new ClassResponse(schoolClass.getId(), schoolClass.getName(), schoolClass.getSequence());
    }

    @Transactional(readOnly = true)
    public PageResponse<ClassResponse> listClasses(int page, int size) {
        Page<SchoolClass> result = classes.findBySchoolIdOrderBySequenceAsc(requireSchool().getId(), pageOf(page, size));
        return new PageResponse<>(
                result.getContent().stream().map(item -> new ClassResponse(item.getId(), item.getName(), item.getSequence())).toList(),
                result.getTotalElements());
    }

    @Transactional
    public SectionResponse createSection(CreateSectionRequest request) {
        School school = requireSchool();
        SchoolClass schoolClass = requireClass(request.classId(), school.getId());
        if (sections.existsBySchoolClassIdAndNameIgnoreCase(schoolClass.getId(), request.name().trim())) {
            throw ApiException.badRequest("Section name is already used");
        }
        Section section = new Section();
        section.setSchoolClass(schoolClass);
        section.setName(request.name().trim());
        if (request.classTeacherEmployeeId() != null) {
            section.setClassTeacher(requireEmployee(request.classTeacherEmployeeId(), school.getId()));
        }
        sections.save(section);
        audit(school, "CREATE", "section", section.getId());
        return sectionResponse(section);
    }

    @Transactional
    public SectionResponse updateSection(Long id, CreateSectionRequest request) {
        School school = requireSchool();
        Section section = requireSection(id, school.getId());
        SchoolClass schoolClass = requireClass(request.classId(), school.getId());
        String name = request.name().trim();
        if ((!schoolClass.getId().equals(section.getSchoolClass().getId()) || !name.equalsIgnoreCase(section.getName()))
                && sections.existsBySchoolClassIdAndNameIgnoreCase(schoolClass.getId(), name)) {
            throw ApiException.badRequest("Section name is already used");
        }
        section.setSchoolClass(schoolClass);
        section.setName(name);
        section.setClassTeacher(request.classTeacherEmployeeId() == null
                ? null
                : requireEmployee(request.classTeacherEmployeeId(), school.getId()));
        sections.save(section);
        audit(school, "UPDATE", "section", section.getId());
        return sectionResponse(section);
    }

    @Transactional
    public SectionResponse assignClassTeacher(Long sectionId, Long employeeId) {
        School school = requireSchool();
        Section section = requireSection(sectionId, school.getId());
        section.setClassTeacher(requireEmployee(employeeId, school.getId()));
        audit(school, "UPDATE", "section", section.getId());
        return sectionResponse(section);
    }

    @Transactional(readOnly = true)
    public List<SectionResponse> listSections() {
        return sections.findForSchool(requireSchool().getId()).stream().map(this::sectionResponse).toList();
    }

    @Transactional
    public SubjectResponse createSubject(CreateSubjectRequest request) {
        School school = requireSchool();
        if (subjects.existsBySchoolIdAndNameIgnoreCase(school.getId(), request.name().trim())) {
            throw ApiException.badRequest("Subject name is already used");
        }
        Subject subject = new Subject();
        subject.setSchool(school);
        subject.setName(request.name().trim());
        subjects.save(subject);
        audit(school, "CREATE", "subject", subject.getId());
        return new SubjectResponse(subject.getId(), subject.getName());
    }

    @Transactional
    public SubjectResponse updateSubject(Long id, CreateSubjectRequest request) {
        School school = requireSchool();
        Subject subject = requireSubject(id, school.getId());
        String name = request.name().trim();
        if (!name.equalsIgnoreCase(subject.getName()) && subjects.existsBySchoolIdAndNameIgnoreCase(school.getId(), name)) {
            throw ApiException.badRequest("Subject name is already used");
        }
        subject.setName(name);
        subjects.save(subject);
        audit(school, "UPDATE", "subject", subject.getId());
        return new SubjectResponse(subject.getId(), subject.getName());
    }

    @Transactional(readOnly = true)
    public PageResponse<SubjectResponse> listSubjects(int page, int size) {
        Page<Subject> result = subjects.findBySchoolIdOrderByNameAsc(requireSchool().getId(), pageOf(page, size));
        return new PageResponse<>(
                result.getContent().stream().map(item -> new SubjectResponse(item.getId(), item.getName())).toList(),
                result.getTotalElements());
    }

    @Transactional
    public OfferingResponse createOffering(CreateOfferingRequest request) {
        School school = requireSchool();
        AcademicYear year = requireYear(request.academicYearId(), school.getId());
        Subject subject = requireSubject(request.subjectId(), school.getId());
        Section section = requireSection(request.sectionId(), school.getId());
        Employee teacher = requireEmployee(request.teacherEmployeeId(), school.getId());
        if (offerings.existsByAcademicYearIdAndSubjectIdAndSectionId(year.getId(), subject.getId(), section.getId())) {
            throw ApiException.badRequest("That subject is already offered to this section");
        }
        Offering offering = new Offering();
        offering.setAcademicYear(year);
        offering.setSubject(subject);
        offering.setSection(section);
        offering.setTeacher(teacher);
        offerings.save(offering);
        audit(school, "CREATE", "offering", offering.getId());
        return offeringResponse(offering);
    }

    @Transactional
    public OfferingResponse updateOffering(Long id, CreateOfferingRequest request) {
        School school = requireSchool();
        Offering offering = requireOffering(id, school.getId());
        AcademicYear year = requireYear(request.academicYearId(), school.getId());
        Subject subject = requireSubject(request.subjectId(), school.getId());
        Section section = requireSection(request.sectionId(), school.getId());
        Employee teacher = requireEmployee(request.teacherEmployeeId(), school.getId());
        boolean sameKey = year.getId().equals(offering.getAcademicYear().getId())
                && subject.getId().equals(offering.getSubject().getId())
                && section.getId().equals(offering.getSection().getId());
        if (!sameKey && offerings.existsByAcademicYearIdAndSubjectIdAndSectionId(year.getId(), subject.getId(), section.getId())) {
            throw ApiException.badRequest("That subject is already offered to this section");
        }
        offering.setAcademicYear(year);
        offering.setSubject(subject);
        offering.setSection(section);
        offering.setTeacher(teacher);
        offerings.save(offering);
        audit(school, "UPDATE", "offering", offering.getId());
        return offeringResponse(offering);
    }

    @Transactional(readOnly = true)
    public List<OfferingResponse> listOfferings() {
        return offerings.findForSchool(requireSchool().getId()).stream().map(this::offeringResponse).toList();
    }

    @Transactional
    public SlotResponse createSlot(CreateSlotRequest request) {
        School school = requireSchool();
        if (!request.startTime().isBefore(request.endTime())) {
            throw ApiException.badRequest("The period must end after it starts");
        }
        Offering offering = requireOffering(request.offeringId(), school.getId());
        TimetableSlot slot = new TimetableSlot();
        slot.setOffering(offering);
        slot.setWeekday(request.weekday().shortValue());
        slot.setStartTime(request.startTime());
        slot.setEndTime(request.endTime());
        slots.save(slot);
        audit(school, "CREATE", "timetable_slot", slot.getId());
        return slotResponse(slot);
    }

    @Transactional
    public SlotResponse updateSlot(Long id, CreateSlotRequest request) {
        School school = requireSchool();
        if (!request.startTime().isBefore(request.endTime())) {
            throw ApiException.badRequest("The period must end after it starts");
        }
        TimetableSlot slot = slots.findById(id)
                .filter(item -> item.getOffering().getAcademicYear().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Timetable period not found"));
        Offering offering = requireOffering(request.offeringId(), school.getId());
        slot.setOffering(offering);
        slot.setWeekday(request.weekday().shortValue());
        slot.setStartTime(request.startTime());
        slot.setEndTime(request.endTime());
        slots.save(slot);
        audit(school, "UPDATE", "timetable_slot", slot.getId());
        return slotResponse(slot);
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> listSlots() {
        return slots.findForSchool(requireSchool().getId()).stream().map(this::slotResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClassResponse getClass(Long id) {
        SchoolClass schoolClass = requireClass(id, requireSchool().getId());
        return new ClassResponse(schoolClass.getId(), schoolClass.getName(), schoolClass.getSequence());
    }

    private School requireSchool() {
        AppUserDetails actor = currentUser.require();
        if (actor.getSchoolId() == null) {
            throw ApiException.notFound("School not found");
        }
        return schools.findById(actor.getSchoolId()).orElseThrow(() -> ApiException.notFound("School not found"));
    }

    private AcademicYear requireYear(Long id, Long schoolId) {
        return years.findById(id)
                .filter(year -> year.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Academic year not found"));
    }

    private SchoolClass requireClass(Long id, Long schoolId) {
        return classes.findById(id)
                .filter(schoolClass -> schoolClass.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Class not found"));
    }

    private Section requireSection(Long id, Long schoolId) {
        return sections.findById(id)
                .filter(section -> section.getSchoolClass().getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Section not found"));
    }

    private Subject requireSubject(Long id, Long schoolId) {
        return subjects.findById(id)
                .filter(subject -> subject.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
    }

    private Offering requireOffering(Long id, Long schoolId) {
        return offerings.findById(id)
                .filter(offering -> offering.getAcademicYear().getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Offering not found"));
    }

    private Employee requireEmployee(Long id, Long schoolId) {
        return employees.findById(id)
                .filter(employee -> employee.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private void audit(School school, String action, String type, Long id) {
        auditService.record(school.getId(), currentUser.require().getId(), action, type, id);
    }

    private YearResponse yearResponse(AcademicYear year) {
        return new YearResponse(year.getId(), year.getName(), year.getStartDate(), year.getEndDate(), year.getStatus().name());
    }

    private SectionResponse sectionResponse(Section section) {
        Long teacherId = section.getClassTeacher() == null ? null : section.getClassTeacher().getId();
        String teacherName = section.getClassTeacher() == null ? null : section.getClassTeacher().getName();
        return new SectionResponse(
                section.getId(),
                section.getSchoolClass().getId(),
                section.getSchoolClass().getName(),
                section.getName(),
                teacherId,
                teacherName);
    }

    private OfferingResponse offeringResponse(Offering offering) {
        String sectionName = offering.getSection().getSchoolClass().getName() + " " + offering.getSection().getName();
        return new OfferingResponse(
                offering.getId(),
                offering.getAcademicYear().getId(),
                offering.getAcademicYear().getName(),
                offering.getSubject().getId(),
                offering.getSubject().getName(),
                offering.getSection().getId(),
                sectionName,
                offering.getTeacher().getId(),
                offering.getTeacher().getName());
    }

    private SlotResponse slotResponse(TimetableSlot slot) {
        Offering offering = slot.getOffering();
        String label = offering.getSubject().getName()
                + " · "
                + offering.getSection().getSchoolClass().getName()
                + " "
                + offering.getSection().getName();
        return new SlotResponse(slot.getId(), offering.getId(), label, slot.getWeekday(), slot.getStartTime(), slot.getEndTime());
    }

    private static Pageable pageOf(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }

    public record PageResponse<T>(List<T> items, long total) {
    }
}
