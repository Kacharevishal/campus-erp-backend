package com.campus.erp.payroll;

import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.identity.RecordStatus;
import com.campus.erp.payroll.PayrollDtos.DeductionLine;
import com.campus.erp.payroll.PayrollDtos.PayPeriodResponse;
import com.campus.erp.payroll.PayrollDtos.RunPayrollRequest;
import com.campus.erp.payroll.PayrollDtos.SalaryLineResponse;
import com.campus.erp.payroll.PayrollDtos.SalarySlipResponse;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class PayrollService {

    private final SchoolAccess access;
    private final EmployeeRepository employees;
    private final PayPeriodRepository periods;
    private final SalarySlipRepository slips;
    private final SalaryLineRepository lines;
    private final AuditService auditService;

    public PayrollService(
            SchoolAccess access,
            EmployeeRepository employees,
            PayPeriodRepository periods,
            SalarySlipRepository slips,
            SalaryLineRepository lines,
            AuditService auditService) {
        this.access = access;
        this.employees = employees;
        this.periods = periods;
        this.slips = slips;
        this.lines = lines;
        this.auditService = auditService;
    }

    @Transactional
    public PayPeriodResponse run(RunPayrollRequest request) {
        if (!access.has("payroll.write")) {
            throw ApiException.notFound("Pay period not found");
        }
        School school = access.requireSchool();
        if (periods.findBySchoolIdAndYearValueAndMonthValue(school.getId(), request.year(), request.month()).isPresent()) {
            throw ApiException.badRequest("Payroll for this month is already published");
        }

        List<Employee> selected = resolveEmployees(school.getId(), request.employeeIds());
        if (selected.isEmpty()) {
            throw ApiException.badRequest("No school payroll employees were selected");
        }

        List<DeductionLine> deductions = request.deductions() == null ? List.of() : request.deductions();
        BigDecimal basic = request.basicSalary().setScale(2, RoundingMode.HALF_UP);
        BigDecimal deductionTotal = deductions.stream()
                .map(DeductionLine::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (deductionTotal.compareTo(basic) > 0) {
            throw ApiException.badRequest("Deductions cannot exceed basic salary");
        }

        PayPeriod period = new PayPeriod();
        period.setSchool(school);
        period.setYearValue(request.year());
        period.setMonthValue(request.month());
        period.setStatus("PUBLISHED");
        period.setRunAt(OffsetDateTime.now());
        period.setRunBy(access.actor().getId());
        periods.save(period);

        for (Employee employee : selected) {
            SalarySlip slip = new SalarySlip();
            slip.setPayPeriod(period);
            slip.setSchoolId(school.getId());
            slip.setEmployee(employee);
            slip.setGrossAmount(basic);
            slip.setDeductionAmount(deductionTotal);
            slip.setNetAmount(basic.subtract(deductionTotal).setScale(2, RoundingMode.HALF_UP));
            slips.save(slip);

            SalaryLine earning = new SalaryLine();
            earning.setSalarySlip(slip);
            earning.setLineType("EARNING");
            earning.setCode("BASIC");
            earning.setAmount(basic);
            lines.save(earning);

            for (DeductionLine deduction : deductions) {
                SalaryLine line = new SalaryLine();
                line.setSalarySlip(slip);
                line.setLineType("DEDUCTION");
                line.setCode(deduction.code().trim().toUpperCase(Locale.ROOT));
                line.setAmount(deduction.amount().setScale(2, RoundingMode.HALF_UP));
                lines.save(line);
            }
        }

        auditService.record(school.getId(), access.actor().getId(), "CREATE", "pay_period", period.getId());
        return toPeriod(period, selected.size());
    }

    @Transactional(readOnly = true)
    public List<PayPeriodResponse> listPeriods() {
        if (!access.has("payroll.write") && !access.has("payroll.read")) {
            throw ApiException.notFound("Pay period not found");
        }
        if (!access.has("payroll.write")) {
            throw ApiException.notFound("Pay period not found");
        }
        School school = access.requireSchool();
        return periods.findBySchoolIdOrderByYearValueDescMonthValueDesc(school.getId()).stream()
                .map(period -> toPeriod(period, slips.findByPayPeriodIdOrderByIdAsc(period.getId()).size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SalarySlipResponse> slipsForPeriod(Long periodId) {
        if (!access.has("payroll.write")) {
            throw ApiException.notFound("Salary slip not found");
        }
        School school = access.requireSchool();
        PayPeriod period = periods.findByIdAndSchoolId(periodId, school.getId())
                .orElseThrow(() -> ApiException.notFound("Pay period not found"));
        return slips.findByPayPeriodIdOrderByIdAsc(period.getId()).stream()
                .map(this::toSlip)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SalarySlipResponse> mySlips() {
        if (!access.has("payroll.read")) {
            throw ApiException.notFound("Salary slip not found");
        }
        School school = access.requireSchool();
        Employee me = employees.findByUserId(access.actor().getId())
                .filter(employee -> employee.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Salary slip not found"));
        if (!"PAYROLL".equals(me.getEngagement())) {
            return List.of();
        }
        return slips.findPublishedForEmployee(school.getId(), me.getId()).stream()
                .map(this::toSlip)
                .toList();
    }

    @Transactional(readOnly = true)
    public SalarySlipResponse slip(Long slipId) {
        School school = access.requireSchool();
        SalarySlip slip = slips.findByIdAndSchoolId(slipId, school.getId())
                .orElseThrow(() -> ApiException.notFound("Salary slip not found"));
        if (access.has("payroll.write")) {
            return toSlip(slip);
        }
        if (!access.has("payroll.read")) {
            throw ApiException.notFound("Salary slip not found");
        }
        Employee me = employees.findByUserId(access.actor().getId())
                .orElseThrow(() -> ApiException.notFound("Salary slip not found"));
        if (!me.getId().equals(slip.getEmployee().getId())) {
            throw ApiException.notFound("Salary slip not found");
        }
        if (!"PUBLISHED".equals(slip.getPayPeriod().getStatus())) {
            throw ApiException.notFound("Salary slip not found");
        }
        return toSlip(slip);
    }

    private List<Employee> resolveEmployees(Long schoolId, List<Long> employeeIds) {
        if (employeeIds == null || employeeIds.isEmpty()) {
            return employees.findBySchoolIdAndEngagementAndStatusOrderByNameAsc(schoolId, "PAYROLL", RecordStatus.ACTIVE);
        }
        Set<Long> wanted = new HashSet<>(employeeIds);
        List<Employee> selected = new ArrayList<>();
        for (Long id : wanted) {
            Employee employee = employees.findByIdAndSchool_Id(id, schoolId)
                    .orElseThrow(() -> ApiException.notFound("Employee not found"));
            if (!"PAYROLL".equals(employee.getEngagement())) {
                throw ApiException.badRequest("Only PAYROLL employees can receive salary slips");
            }
            if (employee.getStatus() != RecordStatus.ACTIVE) {
                throw ApiException.badRequest("Inactive employees cannot be included in payroll");
            }
            selected.add(employee);
        }
        selected.sort((left, right) -> left.getName().compareToIgnoreCase(right.getName()));
        return selected;
    }

    private PayPeriodResponse toPeriod(PayPeriod period, int slipCount) {
        return new PayPeriodResponse(
                period.getId(),
                period.getYearValue(),
                period.getMonthValue(),
                period.getStatus(),
                period.getRunAt(),
                slipCount);
    }

    private SalarySlipResponse toSlip(SalarySlip slip) {
        List<SalaryLineResponse> slipLines = lines.findBySalarySlipIdOrderByIdAsc(slip.getId()).stream()
                .map(line -> new SalaryLineResponse(line.getLineType(), line.getCode(), line.getAmount()))
                .toList();
        Employee employee = slip.getEmployee();
        return new SalarySlipResponse(
                slip.getId(),
                slip.getPayPeriod().getId(),
                slip.getPayPeriod().getYearValue(),
                slip.getPayPeriod().getMonthValue(),
                employee.getId(),
                employee.getName(),
                employee.getEmployeeCode(),
                slip.getGrossAmount(),
                slip.getDeductionAmount(),
                slip.getNetAmount(),
                slipLines);
    }
}
