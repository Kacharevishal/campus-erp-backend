package com.campus.erp.people;

import com.campus.erp.people.EmployeeDtos.CreateEmployeeRequest;
import com.campus.erp.people.EmployeeDtos.EmployeeResponse;
import com.campus.erp.people.EmployeeDtos.ManagerRequest;
import com.campus.erp.people.EmployeeDtos.UpdateEmployeeRequest;
import com.campus.erp.people.EmployeeService.PageResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping("/api/v1/schools/{schoolId}/employees")
    @PreAuthorize("hasAuthority('schools.manage')")
    public EmployeeResponse createForSchool(@PathVariable Long schoolId, @Valid @RequestBody CreateEmployeeRequest request) {
        return employeeService.createForPlatformSchool(schoolId, request);
    }

    @PostMapping("/api/v1/employees")
    @PreAuthorize("hasAuthority('employees.write')")
    public EmployeeResponse create(@Valid @RequestBody CreateEmployeeRequest request) {
        return employeeService.createInOwnSchool(request);
    }

    @GetMapping("/api/v1/employees")
    @PreAuthorize("hasAuthority('employees.write')")
    public PageResponse<EmployeeResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return employeeService.list(page, size);
    }

    @PutMapping("/api/v1/employees/{id}")
    @PreAuthorize("hasAuthority('employees.write')")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return employeeService.update(id, request);
    }

    @PutMapping("/api/v1/employees/{id}/manager")
    @PreAuthorize("hasAuthority('employees.write')")
    public EmployeeResponse changeManager(@PathVariable Long id, @Valid @RequestBody ManagerRequest request) {
        return employeeService.changeManager(id, request.reportsToEmployeeId());
    }
}
