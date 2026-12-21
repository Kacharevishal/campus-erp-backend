package com.campus.erp.transport;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface DriverProfileRepository extends JpaRepository<DriverProfile, Long> {
}

interface AttendantProfileRepository extends JpaRepository<AttendantProfile, Long> {
}

interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    List<Vehicle> findBySchoolIdOrderByRegistrationNoAsc(Long schoolId);
    long countBySchoolIdAndActiveTrue(Long schoolId);
    long countBySchoolId(Long schoolId);
}

interface BusRouteRepository extends JpaRepository<BusRoute, Long> {
    List<BusRoute> findBySchoolIdOrderByNameAsc(Long schoolId);
    long countBySchoolIdAndActiveTrue(Long schoolId);
}

interface RouteStopRepository extends JpaRepository<RouteStop, Long> {
    List<RouteStop> findByRouteIdOrderBySequenceAsc(Long routeId);
}

interface StudentTransportRepository extends JpaRepository<StudentTransport, Long> {
    Optional<StudentTransport> findByStudentIdAndStatus(Long studentId, String status);
    List<StudentTransport> findBySchoolIdOrderByIdDesc(Long schoolId);
    List<StudentTransport> findByRouteIdAndStatus(Long routeId, String status);
    long countBySchoolIdAndStatus(Long schoolId, String status);
}

interface TripRepository extends JpaRepository<Trip, Long> {
    List<Trip> findBySchoolIdOrderByIdDesc(Long schoolId);
    List<Trip> findBySchoolIdAndStatusOrderByIdDesc(Long schoolId, String status);
    Optional<Trip> findByVehicleIdAndStatus(Long vehicleId, String status);
}

interface TripEventRepository extends JpaRepository<TripEvent, Long> {
    List<TripEvent> findByTripIdOrderByAtAsc(Long tripId);
    boolean existsByTripIdAndStudentIdAndEventType(Long tripId, Long studentId, String eventType);
}

interface TripLocationRepository extends JpaRepository<TripLocation, Long> {
    Optional<TripLocation> findFirstByTripIdOrderByRecordedAtDesc(Long tripId);
}

interface VehicleJobRepository extends JpaRepository<VehicleJob, Long> {
    List<VehicleJob> findByVehicle_School_IdOrderByIdDesc(Long schoolId);
}

interface SafetyAlertRepository extends JpaRepository<SafetyAlert, Long> {
    List<SafetyAlert> findBySchoolIdOrderByIdDesc(Long schoolId);
}
