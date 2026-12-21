package com.campus.erp.transport;

import com.campus.erp.academic.AcademicYear;
import com.campus.erp.academic.AcademicYearRepository;
import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.comms.CommsService;
import com.campus.erp.files.FileStore;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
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
import com.campus.erp.transport.TransportDtos.VehicleRequest;
import com.campus.erp.transport.TransportDtos.VehicleResponse;
import com.campus.erp.vendor.VendorService;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class TransportService {

    private final VehicleRepository vehicles;
    private final DriverProfileRepository drivers;
    private final AttendantProfileRepository attendants;
    private final BusRouteRepository routes;
    private final RouteStopRepository stops;
    private final StudentTransportRepository assignments;
    private final TripRepository trips;
    private final TripEventRepository events;
    private final TripLocationRepository locations;
    private final VehicleJobRepository jobs;
    private final SafetyAlertRepository alerts;
    private final EmployeeRepository employees;
    private final AcademicYearRepository years;
    private final AdmissionService admissionService;
    private final VendorService vendorService;
    private final CommsService commsService;
    private final FileStore files;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public TransportService(
            VehicleRepository vehicles,
            DriverProfileRepository drivers,
            AttendantProfileRepository attendants,
            BusRouteRepository routes,
            RouteStopRepository stops,
            StudentTransportRepository assignments,
            TripRepository trips,
            TripEventRepository events,
            TripLocationRepository locations,
            VehicleJobRepository jobs,
            SafetyAlertRepository alerts,
            EmployeeRepository employees,
            AcademicYearRepository years,
            AdmissionService admissionService,
            VendorService vendorService,
            CommsService commsService,
            FileStore files,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.vehicles = vehicles;
        this.drivers = drivers;
        this.attendants = attendants;
        this.routes = routes;
        this.stops = stops;
        this.assignments = assignments;
        this.trips = trips;
        this.events = events;
        this.locations = locations;
        this.jobs = jobs;
        this.alerts = alerts;
        this.employees = employees;
        this.years = years;
        this.admissionService = admissionService;
        this.vendorService = vendorService;
        this.commsService = commsService;
        this.files = files;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public void registerDriver(DriverRequest request) {
        Employee employee = requireEmployee(request.employeeId());
        DriverProfile profile = drivers.findById(employee.getId()).orElseGet(DriverProfile::new);
        profile.setEmployeeId(employee.getId());
        profile.setLicenseNumber(request.licenseNumber().trim());
        profile.setLicenseExpiry(request.licenseExpiry());
        drivers.save(profile);
    }

    @Transactional
    public void registerAttendant(AttendantRequest request) {
        Employee employee = requireEmployee(request.employeeId());
        AttendantProfile profile = attendants.findById(employee.getId()).orElseGet(AttendantProfile::new);
        profile.setEmployeeId(employee.getId());
        attendants.save(profile);
    }

    @Transactional
    public VehicleResponse createVehicle(VehicleRequest request) {
        School school = access.requireSchool();
        String ownership = request.ownership().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("SCHOOL", "VENDOR").contains(ownership)) {
            throw ApiException.badRequest("Ownership must be SCHOOL or VENDOR");
        }
        if ("VENDOR".equals(ownership)) {
            if (request.contractId() == null) {
                throw ApiException.badRequest("A vendor vehicle needs a transport contract");
            }
            vendorService.requireTransportContractId(request.contractId(), school.getId());
        } else if (request.contractId() != null) {
            throw ApiException.badRequest("A school vehicle cannot use a vendor contract");
        }
        Vehicle vehicle = new Vehicle();
        vehicle.setSchool(school);
        applyVehicle(vehicle, request, ownership);
        vehicles.save(vehicle);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "vehicle", vehicle.getId());
        return toVehicle(vehicle);
    }

    @Transactional
    public VehicleResponse updateVehicle(Long id, VehicleRequest request) {
        Vehicle vehicle = requireVehicle(id);
        String ownership = request.ownership().trim().toUpperCase(Locale.ROOT);
        if ("VENDOR".equals(ownership)) {
            if (request.contractId() == null) {
                throw ApiException.badRequest("A vendor vehicle needs a transport contract");
            }
            vendorService.requireTransportContractId(request.contractId(), vehicle.getSchool().getId());
        } else {
            ownership = "SCHOOL";
        }
        applyVehicle(vehicle, request, ownership);
        return toVehicle(vehicle);
    }

    @Transactional
    public VehicleResponse setActive(Long id, boolean active) {
        Vehicle vehicle = requireVehicle(id);
        vehicle.setActive(active);
        return toVehicle(vehicle);
    }

    @Transactional
    public VehicleResponse assignCrew(Long id, AssignCrewRequest request) {
        Vehicle vehicle = requireVehicle(id);
        if (request.driverEmployeeId() != null) {
            if (!drivers.existsById(request.driverEmployeeId())) {
                throw ApiException.badRequest("Register the driver license first");
            }
            vehicle.setDriver(requireEmployee(request.driverEmployeeId()));
        }
        if (request.attendantEmployeeId() != null) {
            if (!attendants.existsById(request.attendantEmployeeId())) {
                throw ApiException.badRequest("Register the attendant first");
            }
            vehicle.setAttendant(requireEmployee(request.attendantEmployeeId()));
        }
        return toVehicle(vehicle);
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listVehicles() {
        return vehicles.findBySchoolIdOrderByRegistrationNoAsc(access.requireSchool().getId()).stream().map(this::toVehicle).toList();
    }

    @Transactional
    public RouteResponse createRoute(RouteRequest request) {
        School school = access.requireSchool();
        BusRoute route = new BusRoute();
        route.setSchool(school);
        route.setName(request.name().trim());
        route.setActive(true);
        if (request.vehicleId() != null) {
            route.setVehicle(requireVehicle(request.vehicleId()));
        }
        routes.save(route);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "route", route.getId());
        return toRoute(route);
    }

    @Transactional
    public RouteResponse updateRoute(Long id, RouteRequest request) {
        BusRoute route = requireRoute(id);
        route.setName(request.name().trim());
        route.setVehicle(request.vehicleId() == null ? null : requireVehicle(request.vehicleId()));
        return toRoute(route);
    }

    @Transactional
    public RouteResponse setRouteActive(Long id, boolean active) {
        BusRoute route = requireRoute(id);
        route.setActive(active);
        return toRoute(route);
    }

    @Transactional(readOnly = true)
    public List<RouteResponse> listRoutes() {
        return routes.findBySchoolIdOrderByNameAsc(access.requireSchool().getId()).stream().map(this::toRoute).toList();
    }

    @Transactional
    public StopResponse addStop(Long routeId, StopRequest request) {
        BusRoute route = requireRoute(routeId);
        RouteStop stop = new RouteStop();
        stop.setRoute(route);
        stop.setName(request.name().trim());
        stop.setAddress(blank(request.address()));
        stop.setSequence(request.sequence());
        stop.setPickupTime(request.pickupTime());
        stop.setDropTime(request.dropTime());
        stops.save(stop);
        return toStop(stop);
    }

    @Transactional(readOnly = true)
    public List<StopResponse> listStops(Long routeId) {
        requireRoute(routeId);
        return stops.findByRouteIdOrderBySequenceAsc(routeId).stream().map(this::toStop).toList();
    }

    @Transactional
    public StudentTransportResponse assignStudent(StudentAssignRequest request) {
        School school = access.requireSchool();
        if (assignments.findByStudentIdAndStatus(request.studentId(), "ACTIVE").isPresent()) {
            throw ApiException.badRequest("The student already has an active transport assignment");
        }
        Student student = entityManager.find(Student.class, request.studentId());
        if (student == null || !student.getSchool().getId().equals(school.getId())) {
            throw ApiException.notFound("Student not found");
        }
        AcademicYear year = years.findById(request.academicYearId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Academic year not found"));
        BusRoute route = requireRoute(request.routeId());
        RouteStop pickup = requireStop(request.pickupStopId(), route.getId());
        RouteStop drop = requireStop(request.dropStopId(), route.getId());
        if (route.getVehicle() != null) {
            long riding = assignments.findByRouteIdAndStatus(route.getId(), "ACTIVE").size();
            if (riding >= route.getVehicle().getCapacity() && route.getVehicle().getCapacity() > 0) {
                throw ApiException.badRequest("The vehicle is at capacity");
            }
        }
        StudentTransport row = new StudentTransport();
        row.setSchool(school);
        row.setAcademicYear(year);
        row.setStudent(student);
        row.setRoute(route);
        row.setPickupStop(pickup);
        row.setDropStop(drop);
        row.setStartDate(request.startDate());
        row.setStatus("ACTIVE");
        assignments.save(row);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "student_transport", row.getId());
        return toAssignment(row);
    }

    @Transactional
    public StudentTransportResponse endAssignment(Long id) {
        StudentTransport row = assignments.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Transport assignment not found"));
        row.setStatus("ENDED");
        row.setEndDate(LocalDate.now());
        return toAssignment(row);
    }

    @Transactional(readOnly = true)
    public List<StudentTransportResponse> listAssignments() {
        return assignments.findBySchoolIdOrderByIdDesc(access.requireSchool().getId()).stream().map(this::toAssignment).toList();
    }

    @Transactional
    public TripResponse createTrip(TripRequest request) {
        School school = access.requireSchool();
        BusRoute route = requireRoute(request.routeId());
        if (route.getVehicle() == null || route.getVehicle().getDriver() == null) {
            throw ApiException.badRequest("Assign a vehicle and driver to the route first");
        }
        String type = request.tripType().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PICKUP", "DROP").contains(type)) {
            throw ApiException.badRequest("Trip type must be PICKUP or DROP");
        }
        Trip trip = new Trip();
        trip.setSchool(school);
        trip.setRoute(route);
        trip.setVehicle(route.getVehicle());
        trip.setDriver(route.getVehicle().getDriver());
        trip.setAttendant(route.getVehicle().getAttendant());
        trip.setTripType(type);
        trip.setScheduledStart(request.scheduledStart());
        trip.setScheduledEnd(request.scheduledEnd());
        trip.setStatus("SCHEDULED");
        trips.save(trip);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "trip", trip.getId());
        return toTrip(trip);
    }

    @Transactional
    public TripResponse startTrip(Long id) {
        Trip trip = requireTrip(id);
        Employee me = currentEmployee();
        if (!access.has("transport.manage") && !trip.getDriver().getId().equals(me.getId())) {
            throw ApiException.notFound("Trip not found");
        }
        if (!"SCHEDULED".equals(trip.getStatus())) {
            throw ApiException.badRequest("This trip cannot be started");
        }
        if (trips.findByVehicleIdAndStatus(trip.getVehicle().getId(), "ACTIVE").isPresent()) {
            throw ApiException.badRequest("This vehicle already has an active trip");
        }
        trip.setStatus("ACTIVE");
        trip.setStartedAt(OffsetDateTime.now());
        auditService.record(trip.getSchool().getId(), access.actor().getId(), "UPDATE", "trip", trip.getId());
        return toTrip(trip);
    }

    @Transactional
    public TripResponse endTrip(Long id) {
        Trip trip = requireTrip(id);
        Employee me = currentEmployee();
        if (!access.has("transport.manage") && !trip.getDriver().getId().equals(me.getId())) {
            throw ApiException.notFound("Trip not found");
        }
        if (!"ACTIVE".equals(trip.getStatus())) {
            throw ApiException.badRequest("This trip is not active");
        }
        trip.setStatus("COMPLETED");
        trip.setEndedAt(OffsetDateTime.now());
        auditService.record(trip.getSchool().getId(), access.actor().getId(), "UPDATE", "trip", trip.getId());
        return toTrip(trip);
    }

    @Transactional(readOnly = true)
    public List<TripResponse> listTrips(String status) {
        School school = access.requireSchool();
        List<Trip> rows = status == null || status.isBlank()
                ? trips.findBySchoolIdOrderByIdDesc(school.getId())
                : trips.findBySchoolIdAndStatusOrderByIdDesc(school.getId(), status.trim().toUpperCase(Locale.ROOT));
        return rows.stream().map(this::toTrip).toList();
    }

    @Transactional(readOnly = true)
    public List<TripStudent> tripStudents(Long tripId) {
        Trip trip = requireOperableTrip(tripId);
        return assignments.findByRouteIdAndStatus(trip.getRoute().getId(), "ACTIVE").stream()
                .map(row -> new TripStudent(
                        row.getStudent().getId(),
                        row.getStudent().getName(),
                        row.getStudent().getAdmissionNo(),
                        row.getStudent().getPhotoFileKey(),
                        row.getPickupStop().getId(),
                        row.getPickupStop().getName()))
                .toList();
    }

    @Transactional
    public void board(Long tripId, BoardRequest request) {
        recordEvent(tripId, request, "BOARDED");
    }

    @Transactional
    public void drop(Long tripId, BoardRequest request) {
        recordEvent(tripId, request, "DROPPED");
    }

    @Transactional
    public AlertResponse missing(Long tripId, BoardRequest request) {
        Trip trip = requireOperableTrip(tripId);
        TripEvent event = recordEvent(tripId, request, "MISSING");
        SafetyAlert alert = new SafetyAlert();
        alert.setSchool(trip.getSchool());
        alert.setStudent(event.getStudent());
        alert.setTripId(trip.getId());
        alert.setKind("MISSING_CHILD");
        alert.setStatus("OPEN");
        alert.setBody(request.note() == null || request.note().isBlank()
                ? "Missing child reported on trip " + trip.getId()
                : request.note().trim());
        alerts.save(alert);
        commsService.notifyLinkedParents(event.getStudent(), "Missing child alert", alert.getBody());
        auditService.record(trip.getSchool().getId(), access.actor().getId(), "CREATE", "safety_alert", alert.getId());
        return toAlert(alert);
    }

    @Transactional
    public LocationResponse postLocation(LocationRequest request) {
        Trip trip = requireTrip(request.tripId());
        Employee me = currentEmployee();
        if (!trip.getDriver().getId().equals(me.getId())) {
            throw ApiException.notFound("Trip not found");
        }
        if (!"ACTIVE".equals(trip.getStatus()) || !trip.getVehicle().getId().equals(request.vehicleId())) {
            throw ApiException.badRequest("Location can only be sent for the active assigned trip");
        }
        if (!trip.getSchool().isLocationSharing()) {
            throw ApiException.badRequest("Location sharing is off for this school");
        }
        if (request.lat() < -90 || request.lat() > 90 || request.lng() < -180 || request.lng() > 180) {
            throw ApiException.badRequest("Latitude or longitude is invalid");
        }
        OffsetDateTime at = request.recordedAt() == null ? OffsetDateTime.now() : request.recordedAt();
        locations.findFirstByTripIdOrderByRecordedAtDesc(trip.getId()).ifPresent(last -> {
            if (Math.abs(last.getLat() - request.lat()) < 0.00001 && Math.abs(last.getLng() - request.lng()) < 0.00001
                    && last.getRecordedAt().plusSeconds(10).isAfter(at)) {
                throw ApiException.badRequest("Duplicate location");
            }
        });
        TripLocation point = new TripLocation();
        point.setTrip(trip);
        point.setLat(request.lat());
        point.setLng(request.lng());
        point.setRecordedAt(at);
        locations.save(point);
        return new LocationResponse(trip.getId(), trip.getVehicle().getId(), point.getLat(), point.getLng(), point.getRecordedAt());
    }

    @Transactional(readOnly = true)
    public LocationResponse latestForTrip(Long tripId) {
        Trip trip = requireTrip(tripId);
        TripLocation point = locations.findFirstByTripIdOrderByRecordedAtDesc(tripId)
                .orElseThrow(() -> ApiException.notFound("Location not found"));
        return new LocationResponse(trip.getId(), trip.getVehicle().getId(), point.getLat(), point.getLng(), point.getRecordedAt());
    }

    @Transactional(readOnly = true)
    public LocationResponse childBus(Long studentId) {
        Student student = admissionService.requireOwnChild(studentId);
        StudentTransport assignment = assignments.findByStudentIdAndStatus(student.getId(), "ACTIVE")
                .orElseThrow(() -> ApiException.notFound("Transport assignment not found"));
        Trip trip = trips.findByVehicleIdAndStatus(assignment.getRoute().getVehicle().getId(), "ACTIVE")
                .orElseThrow(() -> ApiException.notFound("Location not found"));
        return latestForTrip(trip.getId());
    }

    @Transactional
    public JobResponse addJob(Long vehicleId, JobRequest request, MultipartFile file) {
        Vehicle vehicle = requireVehicle(vehicleId);
        if ("VENDOR".equals(vehicle.getOwnership()) && !access.has("transport.manage")) {
            throw ApiException.badRequest("Vendor vehicle work stays on the transport contract");
        }
        String type = request.jobType().trim().toUpperCase(Locale.ROOT);
        VehicleJob job = new VehicleJob();
        job.setVehicle(vehicle);
        job.setJobType(type);
        job.setNotes(blank(request.notes()));
        job.setAmount(request.amount());
        job.setDoneOn(request.doneOn());
        job.setNextServiceOn(request.nextServiceOn());
        if (file != null && !file.isEmpty()) {
            job.setFileKey(files.save(file));
        }
        jobs.save(job);
        return new JobResponse(job.getId(), vehicle.getId(), job.getJobType(), job.getDoneOn(), job.getNextServiceOn());
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listJobs() {
        return jobs.findByVehicle_School_IdOrderByIdDesc(access.requireSchool().getId()).stream()
                .map(job -> new JobResponse(job.getId(), job.getVehicle().getId(), job.getJobType(), job.getDoneOn(), job.getNextServiceOn()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> listAlerts() {
        return alerts.findBySchoolIdOrderByIdDesc(access.requireSchool().getId()).stream().map(this::toAlert).toList();
    }

    @Transactional
    public AlertResponse closeAlert(Long id) {
        SafetyAlert alert = alerts.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Alert not found"));
        alert.setStatus("CLOSED");
        return toAlert(alert);
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        School school = access.requireSchool();
        List<String> documentAlerts = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Vehicle vehicle : vehicles.findBySchoolIdOrderByRegistrationNoAsc(school.getId())) {
            if (expired(vehicle.getFitnessUntil(), today)) {
                documentAlerts.add(vehicle.getRegistrationNo() + " fitness expired");
            }
            if (expired(vehicle.getInsuranceUntil(), today)) {
                documentAlerts.add(vehicle.getRegistrationNo() + " insurance expired");
            }
            if (expired(vehicle.getPollutionUntil(), today)) {
                documentAlerts.add(vehicle.getRegistrationNo() + " pollution certificate expired");
            }
            if (expired(vehicle.getRegistrationUntil(), today)) {
                documentAlerts.add(vehicle.getRegistrationNo() + " registration expired");
            }
        }
        List<AlertResponse> open = alerts.findBySchoolIdOrderByIdDesc(school.getId()).stream()
                .filter(item -> "OPEN".equals(item.getStatus()))
                .map(this::toAlert)
                .toList();
        return new DashboardResponse(
                vehicles.countBySchoolId(school.getId()),
                vehicles.countBySchoolIdAndActiveTrue(school.getId()),
                routes.countBySchoolIdAndActiveTrue(school.getId()),
                drivers.count(),
                attendants.count(),
                assignments.countBySchoolIdAndStatus(school.getId(), "ACTIVE"),
                documentAlerts,
                open);
    }

    private TripEvent recordEvent(Long tripId, BoardRequest request, String type) {
        Trip trip = requireOperableTrip(tripId);
        if (!"ACTIVE".equals(trip.getStatus())) {
            throw ApiException.badRequest("The trip is not active");
        }
        if (events.existsByTripIdAndStudentIdAndEventType(trip.getId(), request.studentId(), type)) {
            throw ApiException.badRequest("That event was already recorded");
        }
        StudentTransport assignment = assignments.findByStudentIdAndStatus(request.studentId(), "ACTIVE")
                .filter(item -> item.getRoute().getId().equals(trip.getRoute().getId()))
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        RouteStop stop = request.stopId() == null ? assignment.getPickupStop() : requireStop(request.stopId(), trip.getRoute().getId());
        TripEvent event = new TripEvent();
        event.setTrip(trip);
        event.setStudent(assignment.getStudent());
        event.setStop(stop);
        event.setEventType(type);
        event.setAt(OffsetDateTime.now());
        event.setRecordedBy(currentEmployee());
        event.setNote(blank(request.note()));
        events.save(event);
        auditService.record(trip.getSchool().getId(), access.actor().getId(), "CREATE", "trip_event", event.getId());
        return event;
    }

    private Trip requireOperableTrip(Long id) {
        Trip trip = requireTrip(id);
        if (access.has("transport.manage")) {
            return trip;
        }
        Employee me = currentEmployee();
        boolean mine = trip.getDriver().getId().equals(me.getId())
                || (trip.getAttendant() != null && trip.getAttendant().getId().equals(me.getId()));
        if (!mine) {
            throw ApiException.notFound("Trip not found");
        }
        return trip;
    }

    private void applyVehicle(Vehicle vehicle, VehicleRequest request, String ownership) {
        vehicle.setRegistrationNo(request.registrationNo().trim().toUpperCase(Locale.ROOT));
        vehicle.setModel(blank(request.model()));
        vehicle.setVehicleType(blank(request.vehicleType()));
        vehicle.setCapacity(Math.max(request.capacity(), 0));
        vehicle.setOwnership(ownership);
        vehicle.setContractId("VENDOR".equals(ownership) ? request.contractId() : null);
        vehicle.setInsuranceUntil(request.insuranceUntil());
        vehicle.setRegistrationUntil(request.registrationUntil());
        vehicle.setFitnessUntil(request.fitnessUntil());
        vehicle.setPollutionUntil(request.pollutionUntil());
    }

    private Vehicle requireVehicle(Long id) {
        return vehicles.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Vehicle not found"));
    }

    private BusRoute requireRoute(Long id) {
        return routes.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Route not found"));
    }

    private RouteStop requireStop(Long id, Long routeId) {
        return stops.findById(id)
                .filter(item -> item.getRoute().getId().equals(routeId))
                .orElseThrow(() -> ApiException.notFound("Stop not found"));
    }

    private Trip requireTrip(Long id) {
        return trips.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Trip not found"));
    }

    private Employee requireEmployee(Long id) {
        return employees.findById(id)
                .filter(item -> item.getSchool().getId().equals(access.requireSchool().getId()))
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private Employee currentEmployee() {
        return employees.findByUserId(access.actor().getId()).orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private boolean expired(LocalDate date, LocalDate today) {
        return date != null && date.isBefore(today);
    }

    private VehicleResponse toVehicle(Vehicle vehicle) {
        LocalDate today = LocalDate.now();
        boolean expired = expired(vehicle.getFitnessUntil(), today)
                || expired(vehicle.getInsuranceUntil(), today)
                || expired(vehicle.getPollutionUntil(), today)
                || expired(vehicle.getRegistrationUntil(), today);
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getRegistrationNo(),
                vehicle.getModel(),
                vehicle.getCapacity(),
                vehicle.getOwnership(),
                vehicle.getContractId(),
                vehicle.getDriver() == null ? null : vehicle.getDriver().getId(),
                vehicle.getAttendant() == null ? null : vehicle.getAttendant().getId(),
                vehicle.getFitnessUntil(),
                vehicle.getInsuranceUntil(),
                vehicle.isActive(),
                expired);
    }

    private RouteResponse toRoute(BusRoute route) {
        return new RouteResponse(route.getId(), route.getName(), route.getVehicle() == null ? null : route.getVehicle().getId(), route.isActive());
    }

    private StopResponse toStop(RouteStop stop) {
        return new StopResponse(stop.getId(), stop.getRoute().getId(), stop.getName(), stop.getAddress(), stop.getSequence(), stop.getPickupTime(), stop.getDropTime());
    }

    private StudentTransportResponse toAssignment(StudentTransport row) {
        return new StudentTransportResponse(row.getId(), row.getStudent().getId(), row.getRoute().getId(), row.getPickupStop().getId(), row.getDropStop().getId(), row.getStatus(), row.getStartDate(), row.getEndDate());
    }

    private TripResponse toTrip(Trip trip) {
        return new TripResponse(
                trip.getId(),
                trip.getRoute().getId(),
                trip.getVehicle().getId(),
                trip.getDriver().getId(),
                trip.getAttendant() == null ? null : trip.getAttendant().getId(),
                trip.getTripType(),
                trip.getStatus(),
                trip.getStartedAt(),
                trip.getEndedAt());
    }

    private AlertResponse toAlert(SafetyAlert alert) {
        return new AlertResponse(alert.getId(), alert.getStudent().getId(), alert.getKind(), alert.getStatus(), alert.getBody(), alert.getCreatedAt());
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
