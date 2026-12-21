package com.campus.erp.library;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface BookRepository extends JpaRepository<Book, Long> {
    List<Book> findBySchoolIdAndActiveTrueOrderByTitleAsc(Long schoolId);
}

interface BookCopyRepository extends JpaRepository<BookCopy, Long> {
}

interface BookLoanRepository extends JpaRepository<BookLoan, Long> {
    List<BookLoan> findByStudentIdOrderByIssuedOnDesc(Long studentId);
}
