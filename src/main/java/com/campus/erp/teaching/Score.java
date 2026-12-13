package com.campus.erp.teaching;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "scores")
@IdClass(Score.Key.class)
public class Score {

    @Id
    @Column(name = "assessment_id")
    private Long assessmentId;

    @Id
    @Column(name = "student_id")
    private Long studentId;

    @Column(nullable = false)
    private BigDecimal marks;

    public Long getAssessmentId() { return assessmentId; }
    public void setAssessmentId(Long assessmentId) { this.assessmentId = assessmentId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public BigDecimal getMarks() { return marks; }
    public void setMarks(BigDecimal marks) { this.marks = marks; }

    public static class Key implements Serializable {
        private Long assessmentId;
        private Long studentId;

        public Key() {
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Key key)) return false;
            return Objects.equals(assessmentId, key.assessmentId) && Objects.equals(studentId, key.studentId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(assessmentId, studentId);
        }
    }
}
