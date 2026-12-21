package com.campus.erp.gate;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

interface VisitorRepository extends JpaRepository<Visitor, Long> {
    List<Visitor> findBySchoolIdOrderByIdDesc(Long schoolId);
    List<Visitor> findBySchoolIdAndStatusOrderByIdDesc(Long schoolId, String status);
}

interface PickupAuthorizationRepository extends JpaRepository<PickupAuthorization, Long> {
    Optional<PickupAuthorization> findByIdAndStudentIdAndValidOn(Long id, Long studentId, LocalDate validOn);
    List<PickupAuthorization> findBySchoolIdAndValidOnOrderByIdDesc(Long schoolId, LocalDate validOn);
}

interface GatePickupRepository extends JpaRepository<GatePickup, Long> {
    List<GatePickup> findBySchoolIdOrderByAtDesc(Long schoolId);
}

interface ReceptionCallRepository extends JpaRepository<ReceptionCall, Long> {
    List<ReceptionCall> findBySchoolIdOrderByIdDesc(Long schoolId);
}
