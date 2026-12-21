package com.campus.erp.teaching;

import com.campus.erp.academic.OfficeDtos.SubjectTeacher;
import com.campus.erp.teaching.ExamDtos.ScheduleRequest;
import com.campus.erp.teaching.ExamDtos.ScheduleResponse;
import com.campus.erp.teaching.ExamDtos.WindowRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @PostMapping("/exam-schedules")
    @PreAuthorize("hasAuthority('exams.schedule')")
    public ScheduleResponse create(@Valid @RequestBody ScheduleRequest request) {
        return examService.create(request);
    }

    @PutMapping("/exam-schedules/{id}")
    @PreAuthorize("hasAuthority('exams.schedule')")
    public ScheduleResponse window(@PathVariable Long id, @Valid @RequestBody WindowRequest request) {
        return examService.setWindow(id, request);
    }

    @PostMapping("/exam-schedules/{id}/publish")
    @PreAuthorize("hasAuthority('exams.schedule')")
    public ScheduleResponse publish(@PathVariable Long id) {
        return examService.publish(id);
    }

    @GetMapping("/exam-schedules")
    @PreAuthorize("hasAnyAuthority('exams.schedule','attendance.read')")
    public List<ScheduleResponse> list(@RequestParam(required = false) Long studentId) {
        return examService.list(studentId);
    }

    @GetMapping("/students/{id}/subject-teachers")
    @PreAuthorize("hasAuthority('attendance.read')")
    public List<SubjectTeacher> subjectTeachers(@PathVariable Long id) {
        return examService.subjectTeachers(id);
    }
}
