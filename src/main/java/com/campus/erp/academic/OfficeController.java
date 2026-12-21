package com.campus.erp.academic;

import com.campus.erp.academic.OfficeDtos.CourseEnrollmentRequest;
import com.campus.erp.academic.OfficeDtos.DepartmentResponse;
import com.campus.erp.academic.OfficeDtos.IdRequest;
import com.campus.erp.academic.OfficeDtos.LessonRequest;
import com.campus.erp.academic.OfficeDtos.LessonResponse;
import com.campus.erp.academic.OfficeDtos.NameRequest;
import com.campus.erp.academic.OfficeDtos.ProgramRequest;
import com.campus.erp.academic.OfficeDtos.ProgramResponse;
import com.campus.erp.academic.OfficeDtos.ResultLine;
import com.campus.erp.academic.OfficeDtos.SectionOverview;
import com.campus.erp.academic.OfficeDtos.SemesterRequest;
import com.campus.erp.academic.OfficeDtos.SemesterResponse;
import com.campus.erp.academic.OfficeDtos.SubjectPlacement;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class OfficeController {

    private final OfficeService officeService;

    public OfficeController(OfficeService officeService) {
        this.officeService = officeService;
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAuthority('classes.write')")
    public DepartmentResponse createDepartment(@Valid @RequestBody NameRequest request) {
        return officeService.createDepartment(request.name());
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAnyAuthority('classes.write','results.read','employees.write')")
    public List<DepartmentResponse> listDepartments() {
        return officeService.listDepartments();
    }

    @PutMapping("/departments/{id}/hod")
    @PreAuthorize("hasAuthority('classes.write')")
    public DepartmentResponse assignHod(@PathVariable Long id, @Valid @RequestBody IdRequest request) {
        return officeService.assignHod(id, request.id());
    }

    @GetMapping("/departments/{id}/results")
    @PreAuthorize("hasAuthority('results.read')")
    public List<ResultLine> departmentResults(@PathVariable Long id) {
        return officeService.departmentResults(id);
    }

    @PostMapping("/programs")
    @PreAuthorize("hasAuthority('classes.write')")
    public ProgramResponse createProgram(@Valid @RequestBody ProgramRequest request) {
        return officeService.createProgram(request);
    }

    @GetMapping("/programs")
    @PreAuthorize("hasAuthority('classes.write')")
    public List<ProgramResponse> listPrograms() {
        return officeService.listPrograms();
    }

    @PostMapping("/semesters")
    @PreAuthorize("hasAuthority('classes.write')")
    public SemesterResponse createSemester(@Valid @RequestBody SemesterRequest request) {
        return officeService.createSemester(request);
    }

    @PutMapping("/subjects/{id}/department")
    @PreAuthorize("hasAuthority('classes.write')")
    public Map<String, Long> placeSubject(@PathVariable Long id, @Valid @RequestBody SubjectPlacement request) {
        return Map.of("id", officeService.placeSubject(id, request).getId());
    }

    @PutMapping("/offerings/{id}/semester")
    @PreAuthorize("hasAuthority('classes.write')")
    public Map<String, Long> assignSemester(@PathVariable Long id, @Valid @RequestBody IdRequest request) {
        return Map.of("id", officeService.assignSemester(id, request.id()).getId());
    }

    @PutMapping("/students/{id}/semester")
    @PreAuthorize("hasAuthority('classes.write')")
    public void assignStudentSemester(@PathVariable Long id, @Valid @RequestBody IdRequest request) {
        officeService.assignStudentSemester(id, request.id());
    }

    @PostMapping("/course-enrollments")
    @PreAuthorize("hasAuthority('classes.write')")
    public Map<String, Long> enrollCourse(@Valid @RequestBody CourseEnrollmentRequest request) {
        return Map.of("id", officeService.enrollCourse(request).getId());
    }

    @PostMapping("/lesson-plans")
    @PreAuthorize("hasAuthority('materials.write')")
    public LessonResponse submitLesson(@Valid @RequestBody LessonRequest request) {
        return officeService.submitLesson(request);
    }

    @GetMapping("/lesson-plans")
    @PreAuthorize("hasAnyAuthority('materials.write','results.read')")
    public List<LessonResponse> listLessons() {
        return officeService.listLessons();
    }

    @PostMapping("/lesson-plans/{id}/review")
    @PreAuthorize("hasAuthority('results.read')")
    public LessonResponse reviewLesson(@PathVariable Long id) {
        return officeService.reviewLesson(id);
    }

    @GetMapping("/sections/{id}/overview")
    @PreAuthorize("hasAnyAuthority('attendance.read','classes.write')")
    public SectionOverview overview(@PathVariable Long id) {
        return officeService.sectionOverview(id);
    }
}
