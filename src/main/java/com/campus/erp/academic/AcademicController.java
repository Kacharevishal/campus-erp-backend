package com.campus.erp.academic;

import com.campus.erp.academic.AcademicDtos.AssignTeacherRequest;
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
import com.campus.erp.academic.AcademicService.PageResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AcademicController {

    private final AcademicService academicService;

    public AcademicController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @PostMapping("/academic-years")
    @PreAuthorize("hasAuthority('classes.write')")
    public YearResponse createYear(@Valid @RequestBody CreateYearRequest request) {
        return academicService.createYear(request);
    }

    @PutMapping("/academic-years/{id}")
    @PreAuthorize("hasAuthority('classes.write')")
    public YearResponse updateYear(@PathVariable Long id, @Valid @RequestBody CreateYearRequest request) {
        return academicService.updateYear(id, request);
    }

    @PostMapping("/academic-years/{id}/activate")
    @PreAuthorize("hasAuthority('classes.write')")
    public YearResponse activateYear(@PathVariable Long id) {
        return academicService.activateYear(id);
    }

    @GetMapping("/academic-years")
    @PreAuthorize("hasAnyAuthority('classes.write','admissions.write','admissions.read','admissions.enroll')")
    public PageResponse<YearResponse> listYears(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return academicService.listYears(page, size);
    }

    @PostMapping("/classes")
    @PreAuthorize("hasAuthority('classes.write')")
    public ClassResponse createClass(@Valid @RequestBody CreateClassRequest request) {
        return academicService.createClass(request);
    }

    @PutMapping("/classes/{id}")
    @PreAuthorize("hasAuthority('classes.write')")
    public ClassResponse updateClass(@PathVariable Long id, @Valid @RequestBody CreateClassRequest request) {
        return academicService.updateClass(id, request);
    }

    @GetMapping("/classes")
    @PreAuthorize("hasAuthority('classes.write')")
    public PageResponse<ClassResponse> listClasses(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return academicService.listClasses(page, size);
    }

    @GetMapping("/classes/{id}")
    @PreAuthorize("hasAuthority('classes.write')")
    public ClassResponse getClass(@PathVariable Long id) {
        return academicService.getClass(id);
    }

    @PostMapping("/sections")
    @PreAuthorize("hasAuthority('classes.write')")
    public SectionResponse createSection(@Valid @RequestBody CreateSectionRequest request) {
        return academicService.createSection(request);
    }

    @PutMapping("/sections/{id}")
    @PreAuthorize("hasAuthority('classes.write')")
    public SectionResponse updateSection(@PathVariable Long id, @Valid @RequestBody CreateSectionRequest request) {
        return academicService.updateSection(id, request);
    }

    @PutMapping("/sections/{id}/class-teacher")
    @PreAuthorize("hasAuthority('classes.write')")
    public SectionResponse assignClassTeacher(@PathVariable Long id, @Valid @RequestBody AssignTeacherRequest request) {
        return academicService.assignClassTeacher(id, request.employeeId());
    }

    @GetMapping("/sections")
    @PreAuthorize("hasAnyAuthority('classes.write','admissions.write','admissions.read','admissions.enroll')")
    public List<SectionResponse> listSections() {
        return academicService.listSections();
    }

    @PostMapping("/subjects")
    @PreAuthorize("hasAuthority('classes.write')")
    public SubjectResponse createSubject(@Valid @RequestBody CreateSubjectRequest request) {
        return academicService.createSubject(request);
    }

    @PutMapping("/subjects/{id}")
    @PreAuthorize("hasAuthority('classes.write')")
    public SubjectResponse updateSubject(@PathVariable Long id, @Valid @RequestBody CreateSubjectRequest request) {
        return academicService.updateSubject(id, request);
    }

    @GetMapping("/subjects")
    @PreAuthorize("hasAuthority('classes.write')")
    public PageResponse<SubjectResponse> listSubjects(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return academicService.listSubjects(page, size);
    }

    @PostMapping("/offerings")
    @PreAuthorize("hasAuthority('classes.write')")
    public OfferingResponse createOffering(@Valid @RequestBody CreateOfferingRequest request) {
        return academicService.createOffering(request);
    }

    @PutMapping("/offerings/{id}")
    @PreAuthorize("hasAuthority('classes.write')")
    public OfferingResponse updateOffering(@PathVariable Long id, @Valid @RequestBody CreateOfferingRequest request) {
        return academicService.updateOffering(id, request);
    }

    @GetMapping("/offerings")
    @PreAuthorize("hasAuthority('classes.write')")
    public List<OfferingResponse> listOfferings() {
        return academicService.listOfferings();
    }

    @PostMapping("/timetable-slots")
    @PreAuthorize("hasAuthority('timetable.write')")
    public SlotResponse createSlot(@Valid @RequestBody CreateSlotRequest request) {
        return academicService.createSlot(request);
    }

    @PutMapping("/timetable-slots/{id}")
    @PreAuthorize("hasAuthority('timetable.write')")
    public SlotResponse updateSlot(@PathVariable Long id, @Valid @RequestBody CreateSlotRequest request) {
        return academicService.updateSlot(id, request);
    }

    @GetMapping("/timetable-slots")
    @PreAuthorize("hasAuthority('timetable.write')")
    public List<SlotResponse> listSlots() {
        return academicService.listSlots();
    }
}
