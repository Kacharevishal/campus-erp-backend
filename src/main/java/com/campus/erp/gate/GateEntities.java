package com.campus.erp.gate;

import com.campus.erp.admission.Parent;
import com.campus.erp.admission.Student;
import com.campus.erp.people.Employee;
import com.campus.erp.school.School;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "visitors")
class Visitor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;
    @Column(nullable = false)
    private String name;
    private String phone;
    private String address;
    @Column(nullable = false)
    private String purpose;
    @Column(name = "host_name")
    private String hostName;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "host_employee_id")
    private Employee hostEmployee;
    @Column(name = "id_detail")
    private String idDetail;
    @Column(name = "pass_no")
    private String passNo;
    @Column(name = "photo_file_key")
    private String photoFileKey;
    @Column(name = "in_at", nullable = false)
    private OffsetDateTime inAt;
    @Column(name = "out_at")
    private OffsetDateTime outAt;
    @Column(nullable = false)
    private String status;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public void setSchool(School school) { this.school = school; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getHostName() { return hostName; }
    public void setHostName(String hostName) { this.hostName = hostName; }
    public Employee getHostEmployee() { return hostEmployee; }
    public void setHostEmployee(Employee hostEmployee) { this.hostEmployee = hostEmployee; }
    public String getIdDetail() { return idDetail; }
    public void setIdDetail(String idDetail) { this.idDetail = idDetail; }
    public String getPassNo() { return passNo; }
    public void setPassNo(String passNo) { this.passNo = passNo; }
    public String getPhotoFileKey() { return photoFileKey; }
    public void setPhotoFileKey(String photoFileKey) { this.photoFileKey = photoFileKey; }
    public OffsetDateTime getInAt() { return inAt; }
    public void setInAt(OffsetDateTime inAt) { this.inAt = inAt; }
    public OffsetDateTime getOutAt() { return outAt; }
    public void setOutAt(OffsetDateTime outAt) { this.outAt = outAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

@Entity
@Table(name = "pickup_authorizations")
class PickupAuthorization {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;
    @Column(name = "visitor_name", nullable = false)
    private String visitorName;
    @Column(name = "visitor_phone")
    private String visitorPhone;
    @Column(name = "valid_on", nullable = false)
    private LocalDate validOn;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private Employee createdBy;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public void setSchool(School school) { this.school = school; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public String getVisitorName() { return visitorName; }
    public void setVisitorName(String visitorName) { this.visitorName = visitorName; }
    public String getVisitorPhone() { return visitorPhone; }
    public void setVisitorPhone(String visitorPhone) { this.visitorPhone = visitorPhone; }
    public LocalDate getValidOn() { return validOn; }
    public void setValidOn(LocalDate validOn) { this.validOn = validOn; }
    public Employee getCreatedBy() { return createdBy; }
    public void setCreatedBy(Employee createdBy) { this.createdBy = createdBy; }
}

@Entity
@Table(name = "gate_pickups")
class GatePickup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Parent parent;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "authorization_id")
    private PickupAuthorization authorization;
    @Column(name = "collector_name", nullable = false)
    private String collectorName;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by", nullable = false)
    private Employee verifiedBy;
    @Column(nullable = false)
    private OffsetDateTime at;

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public void setSchool(School school) { this.school = school; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Parent getParent() { return parent; }
    public void setParent(Parent parent) { this.parent = parent; }
    public PickupAuthorization getAuthorization() { return authorization; }
    public void setAuthorization(PickupAuthorization authorization) { this.authorization = authorization; }
    public String getCollectorName() { return collectorName; }
    public void setCollectorName(String collectorName) { this.collectorName = collectorName; }
    public Employee getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(Employee verifiedBy) { this.verifiedBy = verifiedBy; }
    public OffsetDateTime getAt() { return at; }
    public void setAt(OffsetDateTime at) { this.at = at; }
}

@Entity
@Table(name = "reception_calls")
class ReceptionCall {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;
    @Column(name = "caller_name", nullable = false)
    private String callerName;
    private String phone;
    @Column(nullable = false)
    private String purpose;
    @Column(name = "follow_up_on")
    private LocalDate followUpOn;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_employee_id")
    private Employee assignedEmployee;
    @Column(nullable = false)
    private String status;
    private String notes;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public void setSchool(School school) { this.school = school; }
    public String getCallerName() { return callerName; }
    public void setCallerName(String callerName) { this.callerName = callerName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public LocalDate getFollowUpOn() { return followUpOn; }
    public void setFollowUpOn(LocalDate followUpOn) { this.followUpOn = followUpOn; }
    public Employee getAssignedEmployee() { return assignedEmployee; }
    public void setAssignedEmployee(Employee assignedEmployee) { this.assignedEmployee = assignedEmployee; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
