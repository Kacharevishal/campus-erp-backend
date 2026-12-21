package com.campus.erp.hr;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findBySchoolIdOrderByIdDesc(Long schoolId);
}

interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {
    Optional<LeaveBalance> findByEmployeeIdAndLeaveType(Long employeeId, String leaveType);
    List<LeaveBalance> findByEmployeeId(Long employeeId);
}

interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {
    List<EmployeeDocument> findByEmployeeIdOrderByIdDesc(Long employeeId);
}

interface StaffAttendanceRepository extends JpaRepository<StaffAttendance, Long> {
    List<StaffAttendance> findByEmployeeIdOrderBySessionDateDesc(Long employeeId);
}
