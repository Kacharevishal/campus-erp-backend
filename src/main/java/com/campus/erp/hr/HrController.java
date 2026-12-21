package com.campus.erp.hr;

import com.campus.erp.hr.HrDtos.AttendanceRequest;
import com.campus.erp.hr.HrDtos.AttendanceResponse;
import com.campus.erp.hr.HrDtos.BalanceRequest;
import com.campus.erp.hr.HrDtos.BalanceResponse;
import com.campus.erp.hr.HrDtos.DecisionRequest;
import com.campus.erp.hr.HrDtos.DocumentResponse;
import com.campus.erp.hr.HrDtos.LeaveRequestBody;
import com.campus.erp.hr.HrDtos.LeaveResponse;
import jakarta.validation.Valid;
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
public class HrController {

    private final HrService hrService;

    public HrController(HrService hrService) {
        this.hrService = hrService;
    }

    @PostMapping("/leave-requests")
    @PreAuthorize("hasAuthority('leave.apply')")
    public LeaveResponse apply(@Valid @RequestBody LeaveRequestBody body) {
        return hrService.apply(body);
    }

    @GetMapping("/leave-requests")
    @PreAuthorize("hasAnyAuthority('leave.apply','leave.approve','hr.manage')")
    public List<LeaveResponse> list() {
        return hrService.list();
    }

    @PostMapping("/leave-requests/{id}/recommend")
    @PreAuthorize("hasAuthority('leave.approve')")
    public LeaveResponse recommend(@PathVariable Long id) {
        return hrService.recommend(id);
    }

    @PostMapping("/leave-requests/{id}/decide")
    @PreAuthorize("hasAuthority('leave.approve')")
    public LeaveResponse decide(@PathVariable Long id, @Valid @RequestBody DecisionRequest body) {
        return hrService.decide(id, body);
    }

    @PostMapping("/leave-balances")
    @PreAuthorize("hasAuthority('hr.manage')")
    public ResponseEntity<Void> balance(@Valid @RequestBody BalanceRequest body) {
        hrService.saveBalance(body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/leave-balances")
    @PreAuthorize("hasAuthority('leave.apply')")
    public List<BalanceResponse> myBalances() {
        return hrService.myBalances();
    }

    @PostMapping("/staff-attendance")
    @PreAuthorize("hasAuthority('hr.manage')")
    public ResponseEntity<Void> mark(@Valid @RequestBody AttendanceRequest body) {
        hrService.markStaff(body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/staff-attendance")
    @PreAuthorize("hasAuthority('leave.apply')")
    public List<AttendanceResponse> myAttendance() {
        return hrService.myAttendance();
    }

    @PostMapping("/employees/{id}/documents")
    @PreAuthorize("hasAuthority('hr.manage')")
    public DocumentResponse document(@PathVariable Long id, @RequestParam String docType, @RequestParam MultipartFile file) {
        return hrService.addDocument(id, docType, file);
    }

    @GetMapping("/employees/{id}/documents")
    @PreAuthorize("hasAnyAuthority('hr.manage','leave.apply')")
    public List<DocumentResponse> documents(@PathVariable Long id) {
        return hrService.documents(id);
    }
}
