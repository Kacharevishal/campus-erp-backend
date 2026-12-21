package com.campus.erp.transport;

import com.campus.erp.transport.TransportDtos.AlertResponse;
import com.campus.erp.transport.TransportDtos.AssignCrewRequest;
import com.campus.erp.transport.TransportDtos.AttendantRequest;
import com.campus.erp.transport.TransportDtos.BoardRequest;
import com.campus.erp.transport.TransportDtos.DashboardResponse;
import com.campus.erp.transport.TransportDtos.DriverRequest;
import com.campus.erp.transport.TransportDtos.JobRequest;
import com.campus.erp.transport.TransportDtos.JobResponse;
import com.campus.erp.transport.TransportDtos.LocationRequest;
import com.campus.erp.transport.TransportDtos.LocationResponse;
import com.campus.erp.transport.TransportDtos.RouteRequest;
import com.campus.erp.transport.TransportDtos.RouteResponse;
import com.campus.erp.transport.TransportDtos.StopRequest;
import com.campus.erp.transport.TransportDtos.StopResponse;
import com.campus.erp.transport.TransportDtos.StudentAssignRequest;
import com.campus.erp.transport.TransportDtos.StudentTransportResponse;
import com.campus.erp.transport.TransportDtos.TripRequest;
import com.campus.erp.transport.TransportDtos.TripResponse;
import com.campus.erp.transport.TransportDtos.TripStudent;
import com.campus.erp.transport.TransportDtos.ActiveRequest;
import com.campus.erp.transport.TransportDtos.VehicleRequest;
import com.campus.erp.transport.TransportDtos.VehicleResponse;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class TransportController {

    private final TransportService transportService;

    public TransportController(TransportService transportService) {
        this.transportService = transportService;
    }

    @GetMapping("/transport/dashboard")
    @PreAuthorize("hasAuthority('transport.manage')")
    public DashboardResponse dashboard() {
        return transportService.dashboard();
    }

    @PostMapping("/drivers")
    @PreAuthorize("hasAuthority('transport.manage')")
    public ResponseEntity<Void> driver(@Valid @RequestBody DriverRequest request) {
        transportService.registerDriver(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/attendants")
    @PreAuthorize("hasAuthority('transport.manage')")
    public ResponseEntity<Void> attendant(@Valid @RequestBody AttendantRequest request) {
        transportService.registerAttendant(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/vehicles")
    @PreAuthorize("hasAuthority('transport.manage')")
    public VehicleResponse createVehicle(@Valid @RequestBody VehicleRequest request) {
        return transportService.createVehicle(request);
    }

    @PutMapping("/vehicles/{id}")
    @PreAuthorize("hasAuthority('transport.manage')")
    public VehicleResponse updateVehicle(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return transportService.updateVehicle(id, request);
    }

    @PostMapping("/vehicles/{id}/active")
    @PreAuthorize("hasAuthority('transport.manage')")
    public VehicleResponse active(@PathVariable Long id, @Valid @RequestBody ActiveRequest request) {
        return transportService.setActive(id, Boolean.TRUE.equals(request.active()));
    }

    @PutMapping("/vehicles/{id}/crew")
    @PreAuthorize("hasAuthority('transport.manage')")
    public VehicleResponse crew(@PathVariable Long id, @Valid @RequestBody AssignCrewRequest request) {
        return transportService.assignCrew(id, request);
    }

    @GetMapping("/vehicles")
    @PreAuthorize("hasAnyAuthority('transport.manage','vehicles.maintain')")
    public List<VehicleResponse> vehicles() {
        return transportService.listVehicles();
    }

    @PostMapping("/routes")
    @PreAuthorize("hasAuthority('transport.manage')")
    public RouteResponse createRoute(@Valid @RequestBody RouteRequest request) {
        return transportService.createRoute(request);
    }

    @PutMapping("/routes/{id}")
    @PreAuthorize("hasAuthority('transport.manage')")
    public RouteResponse updateRoute(@PathVariable Long id, @Valid @RequestBody RouteRequest request) {
        return transportService.updateRoute(id, request);
    }

    @PostMapping("/routes/{id}/active")
    @PreAuthorize("hasAuthority('transport.manage')")
    public RouteResponse routeActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest request) {
        return transportService.setRouteActive(id, Boolean.TRUE.equals(request.active()));
    }

    @GetMapping("/routes")
    @PreAuthorize("hasAuthority('transport.manage')")
    public List<RouteResponse> routes() {
        return transportService.listRoutes();
    }

    @PostMapping("/routes/{id}/stops")
    @PreAuthorize("hasAuthority('transport.manage')")
    public StopResponse addStop(@PathVariable Long id, @Valid @RequestBody StopRequest request) {
        return transportService.addStop(id, request);
    }

    @GetMapping("/routes/{id}/stops")
    @PreAuthorize("hasAnyAuthority('transport.manage','trips.operate','trips.board','attendance.read')")
    public List<StopResponse> stops(@PathVariable Long id) {
        return transportService.listStops(id);
    }

    @PostMapping("/student-transport")
    @PreAuthorize("hasAuthority('transport.manage')")
    public StudentTransportResponse assign(@Valid @RequestBody StudentAssignRequest request) {
        return transportService.assignStudent(request);
    }

    @PostMapping("/student-transport/{id}/end")
    @PreAuthorize("hasAuthority('transport.manage')")
    public StudentTransportResponse end(@PathVariable Long id) {
        return transportService.endAssignment(id);
    }

    @GetMapping("/student-transport")
    @PreAuthorize("hasAuthority('transport.manage')")
    public List<StudentTransportResponse> assignments() {
        return transportService.listAssignments();
    }

    @PostMapping("/trips")
    @PreAuthorize("hasAuthority('transport.manage')")
    public TripResponse createTrip(@Valid @RequestBody TripRequest request) {
        return transportService.createTrip(request);
    }

    @PostMapping("/trips/{id}/start")
    @PreAuthorize("hasAuthority('trips.operate')")
    public TripResponse start(@PathVariable Long id) {
        return transportService.startTrip(id);
    }

    @PostMapping("/trips/{id}/end")
    @PreAuthorize("hasAuthority('trips.operate')")
    public TripResponse endTrip(@PathVariable Long id) {
        return transportService.endTrip(id);
    }

    @GetMapping("/trips")
    @PreAuthorize("hasAnyAuthority('transport.manage','trips.operate','trips.board')")
    public List<TripResponse> trips(@RequestParam(required = false) String status) {
        return transportService.listTrips(status);
    }

    @GetMapping("/trips/{id}/students")
    @PreAuthorize("hasAnyAuthority('trips.operate','trips.board','transport.manage')")
    public List<TripStudent> tripStudents(@PathVariable Long id) {
        return transportService.tripStudents(id);
    }

    @PostMapping("/trips/{id}/board")
    @PreAuthorize("hasAuthority('trips.board')")
    public ResponseEntity<Void> board(@PathVariable Long id, @Valid @RequestBody BoardRequest request) {
        transportService.board(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/trips/{id}/drop")
    @PreAuthorize("hasAuthority('trips.board')")
    public ResponseEntity<Void> drop(@PathVariable Long id, @Valid @RequestBody BoardRequest request) {
        transportService.drop(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/trips/{id}/missing")
    @PreAuthorize("hasAuthority('trips.board')")
    public AlertResponse missing(@PathVariable Long id, @Valid @RequestBody BoardRequest request) {
        return transportService.missing(id, request);
    }

    @PostMapping("/trip-locations")
    @PreAuthorize("hasAuthority('trips.operate')")
    public LocationResponse location(@Valid @RequestBody LocationRequest request) {
        return transportService.postLocation(request);
    }

    @GetMapping("/trips/{id}/location")
    @PreAuthorize("hasAnyAuthority('transport.manage','trips.operate')")
    public LocationResponse tripLocation(@PathVariable Long id) {
        return transportService.latestForTrip(id);
    }

    @GetMapping("/students/{id}/bus-location")
    @PreAuthorize("hasAuthority('attendance.read')")
    public LocationResponse childBus(@PathVariable Long id) {
        return transportService.childBus(id);
    }

    @PostMapping("/vehicles/{id}/jobs")
    @PreAuthorize("hasAnyAuthority('vehicles.maintain','transport.manage')")
    public JobResponse job(@PathVariable Long id, @Valid @RequestBody JobRequest request) {
        return transportService.addJob(id, request, null);
    }

    @GetMapping("/vehicle-jobs")
    @PreAuthorize("hasAnyAuthority('vehicles.maintain','transport.manage')")
    public List<JobResponse> jobs() {
        return transportService.listJobs();
    }

    @GetMapping("/safety-alerts")
    @PreAuthorize("hasAuthority('transport.manage')")
    public List<AlertResponse> alerts() {
        return transportService.listAlerts();
    }

    @PostMapping("/safety-alerts/{id}/close")
    @PreAuthorize("hasAuthority('transport.manage')")
    public AlertResponse closeAlert(@PathVariable Long id) {
        return transportService.closeAlert(id);
    }
}
