package com.campus.erp.sports;

import com.campus.erp.sports.SportsService.EventRequest;
import com.campus.erp.sports.SportsService.EventResponse;
import com.campus.erp.sports.SportsService.ResultRequest;
import com.campus.erp.sports.SportsService.ResultResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
public class SportsController {

    private final SportsService sportsService;

    public SportsController(SportsService sportsService) {
        this.sportsService = sportsService;
    }

    @PostMapping("/sports-events")
    @PreAuthorize("hasAnyAuthority('attendance.mark','classes.write')")
    public EventResponse create(@Valid @RequestBody EventRequest request) {
        return sportsService.create(request);
    }

    @GetMapping("/sports-events")
    @PreAuthorize("hasAnyAuthority('attendance.mark','classes.write')")
    public List<EventResponse> list() {
        return sportsService.list();
    }

    @PostMapping("/sports-events/{id}/results")
    @PreAuthorize("hasAnyAuthority('attendance.mark','classes.write')")
    public ResponseEntity<Void> record(@PathVariable Long id, @Valid @RequestBody ResultRequest request) {
        sportsService.record(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/students/{id}/sports")
    @PreAuthorize("hasAnyAuthority('attendance.mark','attendance.read','classes.write')")
    public List<ResultResponse> history(@PathVariable Long id) {
        return sportsService.history(id);
    }
}
