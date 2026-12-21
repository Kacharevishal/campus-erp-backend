package com.campus.erp.health;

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

import java.time.OffsetDateTime;

@Entity
@Table(name = "health_incidents")
class HealthIncident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;
    @Column(name = "incident_at", nullable = false)
    private OffsetDateTime incidentAt;
    @Column(nullable = false)
    private String description;
    @Column(name = "action_taken")
    private String actionTaken;
    @Column(name = "follow_up")
    private String followUp;
    @Column(nullable = false)
    private String status;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by", nullable = false)
    private Employee recordedBy;
    @Column(name = "parents_notified", nullable = false)
    private boolean parentsNotified;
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
    public OffsetDateTime getIncidentAt() { return incidentAt; }
    public void setIncidentAt(OffsetDateTime incidentAt) { this.incidentAt = incidentAt; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getActionTaken() { return actionTaken; }
    public void setActionTaken(String actionTaken) { this.actionTaken = actionTaken; }
    public String getFollowUp() { return followUp; }
    public void setFollowUp(String followUp) { this.followUp = followUp; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Employee getRecordedBy() { return recordedBy; }
    public void setRecordedBy(Employee recordedBy) { this.recordedBy = recordedBy; }
    public boolean isParentsNotified() { return parentsNotified; }
    public void setParentsNotified(boolean parentsNotified) { this.parentsNotified = parentsNotified; }
}
