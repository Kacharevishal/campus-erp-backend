package com.campus.erp.teaching;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "attendance_marks")
@IdClass(AttendanceMark.Key.class)
public class AttendanceMark {

    @Id
    @Column(name = "session_id")
    private Long sessionId;

    @Id
    @Column(name = "student_id")
    private Long studentId;

    @Column(nullable = false)
    private String status;

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public static class Key implements Serializable {
        private Long sessionId;
        private Long studentId;

        public Key() {
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Key key)) return false;
            return Objects.equals(sessionId, key.sessionId) && Objects.equals(studentId, key.studentId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(sessionId, studentId);
        }
    }
}
