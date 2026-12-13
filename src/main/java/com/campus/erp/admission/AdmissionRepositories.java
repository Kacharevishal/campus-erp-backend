package com.campus.erp.admission;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

interface EnquiryRepository extends JpaRepository<Enquiry, Long> {
    List<Enquiry> findBySchoolIdOrderByCreatedAtDesc(Long schoolId);
}

interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findBySchoolIdOrderByCreatedAtDesc(Long schoolId);
}

interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
    boolean existsBySchoolIdAndAdmissionNoIgnoreCase(Long schoolId, String admissionNo);
    List<Student> findBySchoolIdOrderByNameAsc(Long schoolId);
}

interface GuardianRepository extends JpaRepository<Parent, Long> {
    Optional<Parent> findByUserId(Long userId);

    @Query("""
            select p from Parent p
            join p.user u
            where p.school.id = :schoolId and lower(u.email) = lower(:email)
            """)
    Optional<Parent> findBySchoolAndEmail(Long schoolId, String email);

    @Query("""
            select p from Parent p
            where p.school.id = :schoolId and p.phone = :phone
            """)
    Optional<Parent> findBySchoolAndPhone(Long schoolId, String phone);
}

interface StudentParentRepository extends JpaRepository<StudentParent, StudentParent.Key> {
    List<StudentParent> findByParentId(Long parentId);
    boolean existsByStudentIdAndParentId(Long studentId, Long parentId);
    List<StudentParent> findByStudentId(Long studentId);
}

interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {
}

interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByAcademicYearIdAndStatus(Long academicYearId, String status);
    boolean existsByAcademicYearIdAndStatus(Long academicYearId, String status);
    List<Enrollment> findBySectionIdAndAcademicYearIdAndStatus(Long sectionId, Long yearId, String status);
    Optional<Enrollment> findByStudentIdAndAcademicYearId(Long studentId, Long yearId);
    Optional<Enrollment> findByStudentIdAndStatus(Long studentId, String status);
}
