package com.campus.erp.payroll;

import com.campus.erp.payroll.PayrollDtos.PayPeriodResponse;
import com.campus.erp.payroll.PayrollDtos.RunPayrollRequest;
import com.campus.erp.payroll.PayrollDtos.SalarySlipResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @PostMapping("/pay-periods/run")
    @PreAuthorize("hasAuthority('payroll.write')")
    public PayPeriodResponse run(@Valid @RequestBody RunPayrollRequest request) {
        return payrollService.run(request);
    }

    @GetMapping("/pay-periods")
    @PreAuthorize("hasAuthority('payroll.write')")
    public List<PayPeriodResponse> listPeriods() {
        return payrollService.listPeriods();
    }

    @GetMapping("/pay-periods/{id}/slips")
    @PreAuthorize("hasAuthority('payroll.write')")
    public List<SalarySlipResponse> slipsForPeriod(@PathVariable Long id) {
        return payrollService.slipsForPeriod(id);
    }

    @GetMapping("/me/salary-slips")
    @PreAuthorize("hasAuthority('payroll.read')")
    public List<SalarySlipResponse> mySlips() {
        return payrollService.mySlips();
    }

    @GetMapping("/salary-slips/{id}")
    @PreAuthorize("hasAnyAuthority('payroll.read','payroll.write')")
    public SalarySlipResponse slip(@PathVariable Long id) {
        return payrollService.slip(id);
    }
}
