package com.campus.erp.teaching;

import com.campus.erp.teaching.TeachingDtos.AssessmentRequest;
import com.campus.erp.teaching.TeachingDtos.AssessmentResponse;
import com.campus.erp.teaching.TeachingDtos.CalendarRequest;
import com.campus.erp.teaching.TeachingDtos.CalendarResponse;
import com.campus.erp.teaching.TeachingDtos.HomeworkRequest;
import com.campus.erp.teaching.TeachingDtos.HomeworkResponse;
import com.campus.erp.teaching.TeachingDtos.MaterialResponse;
import com.campus.erp.teaching.TeachingDtos.MonthAttendance;
import com.campus.erp.teaching.TeachingDtos.ResultResponse;
import com.campus.erp.teaching.TeachingDtos.ScoresRequest;
import com.campus.erp.teaching.TeachingDtos.SlotResponse;
import com.campus.erp.teaching.TeachingDtos.TakeAttendanceRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class TeachingController {

    private final TeachingService teachingService;

    public TeachingController(TeachingService teachingService) {
        this.teachingService = teachingService;
    }

    @PostMapping("/attendance-sessions")
    @PreAuthorize("hasAuthority('attendance.mark')")
    public ResponseEntity<Void> take(@Valid @RequestBody TakeAttendanceRequest request) {
        teachingService.takeAttendance(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/students/{id}/attendance")
    @PreAuthorize("hasAnyAuthority('attendance.read','attendance.mark')")
    public MonthAttendance month(@PathVariable Long id, @RequestParam int year, @RequestParam int month) {
        return teachingService.month(id, year, month);
    }

    @PostMapping("/homework")
    @PreAuthorize("hasAuthority('homework.write')")
    public HomeworkResponse createHomework(@Valid @RequestBody HomeworkRequest request) {
        return teachingService.createHomework(request);
    }

    @GetMapping("/homework")
    @PreAuthorize("hasAnyAuthority('homework.write','attendance.read')")
    public List<HomeworkResponse> listHomework(@RequestParam(required = false) Long offeringId, @RequestParam(required = false) Long studentId) {
        return teachingService.listHomework(offeringId, studentId);
    }

    @PostMapping("/homework/{id}/submissions")
    @PreAuthorize("hasAuthority('attendance.read')")
    public ResponseEntity<Void> submit(@PathVariable Long id, @RequestParam(required = false) Long studentId, @RequestParam(required = false) MultipartFile file) {
        teachingService.submitHomework(id, studentId, file);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/materials")
    @PreAuthorize("hasAuthority('materials.write')")
    public MaterialResponse createMaterial(@RequestParam Long offeringId, @RequestParam String title, @RequestParam MultipartFile file) {
        return teachingService.createMaterial(offeringId, title, file);
    }

    @GetMapping("/materials")
    @PreAuthorize("hasAnyAuthority('materials.write','attendance.read')")
    public List<MaterialResponse> listMaterials(@RequestParam(required = false) Long offeringId, @RequestParam(required = false) Long studentId) {
        return teachingService.listMaterials(offeringId, studentId);
    }

    @GetMapping("/materials/{id}/file")
    @PreAuthorize("hasAnyAuthority('materials.write','attendance.read')")
    public ResponseEntity<Resource> materialFile(@PathVariable Long id, @RequestParam(required = false) Long studentId) {
        return ResponseEntity.ok(teachingService.materialFile(id, studentId));
    }

    @PostMapping("/assessments")
    @PreAuthorize("hasAuthority('marks.enter')")
    public AssessmentResponse createAssessment(@Valid @RequestBody AssessmentRequest request) {
        return teachingService.createAssessment(request);
    }

    @PostMapping("/assessments/{id}/scores")
    @PreAuthorize("hasAuthority('marks.enter')")
    public ResponseEntity<Void> scores(@PathVariable Long id, @Valid @RequestBody ScoresRequest request) {
        teachingService.enterScores(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/assessments/{id}/release")
    @PreAuthorize("hasAuthority('marks.publish')")
    public AssessmentResponse release(@PathVariable Long id) {
        return teachingService.release(id);
    }

    @GetMapping("/students/{id}/results")
    @PreAuthorize("hasAnyAuthority('results.read','marks.enter')")
    public List<ResultResponse> results(@PathVariable Long id) {
        return teachingService.results(id);
    }

    @PostMapping("/calendar-events")
    @PreAuthorize("hasAnyAuthority('notices.publish','classes.write')")
    public CalendarResponse createEvent(@Valid @RequestBody CalendarRequest request) {
        return teachingService.createEvent(request);
    }

    @GetMapping("/calendar-events")
    @PreAuthorize("hasAnyAuthority('notices.publish','classes.write','attendance.read')")
    public List<CalendarResponse> listEvents() {
        return teachingService.listEvents();
    }

    @GetMapping("/my/timetable")
    @PreAuthorize("hasAuthority('attendance.read')")
    public List<SlotResponse> timetable(@RequestParam(required = false) Long studentId) {
        return teachingService.timetable(studentId);
    }
}
