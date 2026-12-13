package com.campus.erp.admission;

import com.campus.erp.academic.AcademicDtos.YearResponse;
import com.campus.erp.academic.AcademicYear;
import com.campus.erp.admission.AdmissionDtos.ApplicationResponse;
import com.campus.erp.admission.AdmissionDtos.CloseYearRequest;
import com.campus.erp.admission.AdmissionDtos.CreateApplicationRequest;
import com.campus.erp.admission.AdmissionDtos.CreateEnquiryRequest;
import com.campus.erp.admission.AdmissionDtos.EmergencyResponse;
import com.campus.erp.admission.AdmissionDtos.EnrollRequest;
import com.campus.erp.admission.AdmissionDtos.EnquiryResponse;
import com.campus.erp.admission.AdmissionDtos.StudentResponse;
import com.campus.erp.admission.AdmissionDtos.TransferRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class AdmissionController {

    private final AdmissionService admissionService;

    public AdmissionController(AdmissionService admissionService) {
        this.admissionService = admissionService;
    }

    @PostMapping("/enquiries")
    @PreAuthorize("hasAuthority('admissions.write')")
    public EnquiryResponse createEnquiry(@Valid @RequestBody CreateEnquiryRequest request) {
        return admissionService.createEnquiry(request);
    }

    @GetMapping("/enquiries")
    @PreAuthorize("hasAuthority('admissions.read')")
    public List<EnquiryResponse> listEnquiries() {
        return admissionService.listEnquiries();
    }

    @PostMapping("/applications")
    @PreAuthorize("hasAuthority('admissions.write')")
    public ApplicationResponse createApplication(@Valid @RequestBody CreateApplicationRequest request) {
        return admissionService.createApplication(request);
    }

    @GetMapping("/applications")
    @PreAuthorize("hasAuthority('admissions.read')")
    public List<ApplicationResponse> listApplications() {
        return admissionService.listApplications();
    }

    @PostMapping("/applications/{id}/accept")
    @PreAuthorize("hasAuthority('admissions.read')")
    public ApplicationResponse accept(@PathVariable Long id) {
        return admissionService.accept(id);
    }

    @PostMapping("/applications/{id}/documents")
    @PreAuthorize("hasAuthority('admissions.write')")
    public ResponseEntity<Void> addDocument(@PathVariable Long id, @RequestParam String docType, @RequestParam MultipartFile file) {
        admissionService.addApplicationDocument(id, docType, file);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/applications/{id}/enroll")
    @PreAuthorize("hasAuthority('admissions.enroll')")
    public StudentResponse enroll(@PathVariable Long id, @Valid @RequestBody EnrollRequest request) {
        return admissionService.enroll(id, request);
    }

    @GetMapping("/students")
    @PreAuthorize("hasAuthority('students.read')")
    public List<StudentResponse> listStudents() {
        return admissionService.listStudents();
    }

    @GetMapping("/students/{id}")
    @PreAuthorize("hasAnyAuthority('students.read','attendance.read','attendance.mark')")
    public StudentResponse getStudent(@PathVariable Long id) {
        return admissionService.getStudent(id);
    }

    @GetMapping("/students/{id}/emergency")
    public EmergencyResponse emergency(@PathVariable Long id) {
        return admissionService.emergency(id);
    }

    @PostMapping("/students/{id}/transfer")
    @PreAuthorize("hasAuthority('students.write')")
    public StudentResponse transfer(@PathVariable Long id, @Valid @RequestBody TransferRequest request) {
        return admissionService.transfer(id, request.sectionId());
    }

    @PostMapping("/students/{id}/photo")
    public ResponseEntity<Void> photo(@PathVariable Long id, @RequestParam MultipartFile file) {
        admissionService.updatePhoto(id, file);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/academic-years/{id}/close")
    @PreAuthorize("hasAuthority('classes.write')")
    public YearResponse closeYear(@PathVariable Long id, @Valid @RequestBody CloseYearRequest request) {
        AcademicYear next = admissionService.closeYear(id, request);
        return new YearResponse(next.getId(), next.getName(), next.getStartDate(), next.getEndDate(), next.getStatus().name());
    }

    @GetMapping("/me/student")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentResponse me() {
        return admissionService.currentStudent();
    }

    @GetMapping("/me/children")
    @PreAuthorize("hasRole('PARENT')")
    public List<StudentResponse> children() {
        return admissionService.currentChildren();
    }

    @PutMapping("/me/contact")
    public ResponseEntity<Void> contact(@RequestBody Map<String, String> body) {
        admissionService.updateContact(body.get("email"), body.get("phone"));
        return ResponseEntity.noContent().build();
    }
}
