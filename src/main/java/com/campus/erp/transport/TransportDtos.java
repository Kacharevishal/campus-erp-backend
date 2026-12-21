package com.campus.erp.transport;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public final class TransportDtos {
    private TransportDtos() {
    }

    public record DriverRequest(@NotNull Long employeeId, @NotBlank String licenseNumber, LocalDate licenseExpiry) {
    }

    public record AttendantRequest(@NotNull Long employeeId) {
    }

    public record ActiveRequest(@NotNull Boolean active) {
    }

    public record VehicleRequest(
            @NotBlank String registrationNo,
            String model,
            String vehicleType,
            @NotNull @Min(value = 1, message = "Capacity must be at least 1") Integer capacity,
            @NotBlank String ownership,
            Long contractId,
            LocalDate insuranceUntil,
            LocalDate registrationUntil,
            LocalDate fitnessUntil,
            LocalDate pollutionUntil
    ) {
    }

    public record VehicleResponse(
            Long id,
            String registrationNo,
            String model,
            int capacity,
            String ownership,
            Long contractId,
            Long driverEmployeeId,
            Long attendantEmployeeId,
            LocalDate fitnessUntil,
            LocalDate insuranceUntil,
            boolean active,
            boolean documentsExpired
    ) {
    }

    public record AssignCrewRequest(Long driverEmployeeId, Long attendantEmployeeId) {
    }

    public record RouteRequest(@NotBlank String name, Long vehicleId) {
    }

    public record RouteResponse(Long id, String name, Long vehicleId, boolean active) {
    }

    public record StopRequest(@NotBlank String name, String address, @NotNull Integer sequence, LocalTime pickupTime, LocalTime dropTime) {
    }

    public record StopResponse(Long id, Long routeId, String name, String address, int sequence, LocalTime pickupTime, LocalTime dropTime) {
    }

    public record StudentAssignRequest(
            @NotNull Long studentId,
            @NotNull Long academicYearId,
            @NotNull Long routeId,
            @NotNull Long pickupStopId,
            @NotNull Long dropStopId,
            @NotNull LocalDate startDate
    ) {
    }

    public record StudentTransportResponse(Long id, Long studentId, Long routeId, Long pickupStopId, Long dropStopId, String status, LocalDate startDate, LocalDate endDate) {
    }

    public record TripRequest(
            @NotNull Long routeId,
            @NotBlank String tripType,
            OffsetDateTime scheduledStart,
            OffsetDateTime scheduledEnd
    ) {
    }

    public record TripResponse(
            Long id,
            Long routeId,
            Long vehicleId,
            Long driverEmployeeId,
            Long attendantEmployeeId,
            String tripType,
            String status,
            OffsetDateTime startedAt,
            OffsetDateTime endedAt
    ) {
    }

    public record BoardRequest(@NotNull Long studentId, Long stopId, String note) {
    }

    public record LocationRequest(@NotNull Long vehicleId, @NotNull Long tripId, @NotNull Double lat, @NotNull Double lng, OffsetDateTime recordedAt) {
    }

    public record LocationResponse(Long tripId, Long vehicleId, double lat, double lng, OffsetDateTime recordedAt) {
    }

    public record JobRequest(@NotBlank String jobType, String notes, BigDecimal amount, LocalDate doneOn, LocalDate nextServiceOn) {
    }

    public record JobResponse(Long id, Long vehicleId, String jobType, LocalDate doneOn, LocalDate nextServiceOn) {
    }

    public record AlertResponse(Long id, Long studentId, String kind, String status, String body, OffsetDateTime createdAt) {
    }

    public record TripStudent(Long studentId, String name, String admissionNo, String photoFileKey, Long pickupStopId, String pickupStopName) {
    }

    public record DashboardResponse(
            long totalVehicles,
            long activeVehicles,
            long totalRoutes,
            long drivers,
            long attendants,
            long studentsOnTransport,
            List<String> documentAlerts,
            List<AlertResponse> openAlerts
    ) {
    }
}
