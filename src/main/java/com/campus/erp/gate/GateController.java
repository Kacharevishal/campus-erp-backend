package com.campus.erp.gate;

import com.campus.erp.gate.GateService.AuthRequest;
import com.campus.erp.gate.GateService.AuthResponse;
import com.campus.erp.gate.GateService.CallRequest;
import com.campus.erp.gate.GateService.CallResponse;
import com.campus.erp.gate.GateService.PickupRequest;
import com.campus.erp.gate.GateService.PickupResponse;
import com.campus.erp.gate.GateService.VisitorRequest;
import com.campus.erp.gate.GateService.VisitorResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class GateController {

    private final GateService gateService;

    public GateController(GateService gateService) {
        this.gateService = gateService;
    }

    @GetMapping("/gate/dashboard")
    @PreAuthorize("hasAnyAuthority('visitors.write','pickup.verify')")
    public Map<String, Object> dashboard() {
        return gateService.dashboard();
    }

    @PostMapping("/visitors")
    @PreAuthorize("hasAuthority('visitors.write')")
    public VisitorResponse register(@Valid @RequestBody VisitorRequest request) {
        return gateService.register(request);
    }

    @PostMapping("/visitors/{id}/exit")
    @PreAuthorize("hasAuthority('visitors.write')")
    public VisitorResponse exit(@PathVariable Long id) {
        return gateService.exit(id);
    }

    @GetMapping("/visitors")
    @PreAuthorize("hasAuthority('visitors.write')")
    public List<VisitorResponse> list(@RequestParam(required = false) String status) {
        return gateService.list(status);
    }

    @PostMapping("/pickup-authorizations")
    @PreAuthorize("hasAnyAuthority('admissions.write','students.write','classes.write')")
    public AuthResponse authorize(@Valid @RequestBody AuthRequest request) {
        return gateService.authorize(request);
    }

    @GetMapping("/students/{id}/guardians")
    @PreAuthorize("hasAuthority('pickup.verify')")
    public List<Map<String, Object>> guardians(@PathVariable Long id) {
        return gateService.guardians(id);
    }

    @PostMapping("/gate-pickups")
    @PreAuthorize("hasAuthority('pickup.verify')")
    public PickupResponse pickup(@Valid @RequestBody PickupRequest request) {
        return gateService.pickup(request);
    }

    @GetMapping("/gate-pickups")
    @PreAuthorize("hasAuthority('pickup.verify')")
    public List<PickupResponse> history() {
        return gateService.pickupHistory();
    }

    @PostMapping("/reception-calls")
    @PreAuthorize("hasAuthority('visitors.write')")
    public CallResponse call(@Valid @RequestBody CallRequest request) {
        return gateService.createCall(request);
    }

    @GetMapping("/reception-calls")
    @PreAuthorize("hasAuthority('visitors.write')")
    public List<CallResponse> calls() {
        return gateService.listCalls();
    }
}
