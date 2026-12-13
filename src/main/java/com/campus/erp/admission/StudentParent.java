package com.campus.erp.admission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "student_parents")
@IdClass(StudentParent.Key.class)
public class StudentParent {

    @Id
    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Id
    @ManyToOne(optional = false)
    @JoinColumn(name = "parent_id", nullable = false)
    private Parent parent;

    @Column(nullable = false)
    private String relation;

    @Column(name = "is_primary", nullable = false)
    private boolean primaryGuardian;

    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Parent getParent() { return parent; }
    public void setParent(Parent parent) { this.parent = parent; }
    public String getRelation() { return relation; }
    public void setRelation(String relation) { this.relation = relation; }
    public boolean isPrimaryGuardian() { return primaryGuardian; }
    public void setPrimaryGuardian(boolean primaryGuardian) { this.primaryGuardian = primaryGuardian; }

    public static class Key implements Serializable {
        private Long student;
        private Long parent;

        public Key() {
        }

        public Key(Long student, Long parent) {
            this.student = student;
            this.parent = parent;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            return Objects.equals(student, key.student) && Objects.equals(parent, key.parent);
        }

        @Override
        public int hashCode() {
            return Objects.hash(student, parent);
        }
    }
}
