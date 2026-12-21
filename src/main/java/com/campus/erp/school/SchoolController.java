package com.campus.erp.school;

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

@RestController
@RequestMapping("/api/v1/schools")
public class SchoolController {

    private final SchoolService schoolService;

    public SchoolController(SchoolService schoolService) {
        this.schoolService = schoolService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('schools.manage')")
    public SchoolResponse create(@Valid @RequestBody CreateSchoolRequest request) {
        return schoolService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('schools.manage')")
    public List<SchoolResponse> list() {
        return schoolService.list();
    }

    @GetMapping("/{id}")
    public SchoolResponse get(@PathVariable Long id) {
        return schoolService.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('schools.manage')")
    public SchoolResponse update(@PathVariable Long id, @Valid @RequestBody UpdateSchoolRequest request) {
        return schoolService.update(id, request);
    }
}
