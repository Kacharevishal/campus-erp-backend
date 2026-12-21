package com.campus.erp.library;

import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.library.LibraryDtos.BookRequest;
import com.campus.erp.library.LibraryDtos.BookResponse;
import com.campus.erp.library.LibraryDtos.CopyRequest;
import com.campus.erp.library.LibraryDtos.LoanRequest;
import com.campus.erp.library.LibraryDtos.LoanResponse;
import com.campus.erp.library.LibraryDtos.RuleRequest;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class LibraryService {

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final BookLoanRepository loans;
    private final AdmissionService admissionService;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public LibraryService(BookRepository books, BookCopyRepository copies, BookLoanRepository loans, AdmissionService admissionService, AuditService auditService, SchoolAccess access, EntityManager entityManager) {
        this.books = books;
        this.copies = copies;
        this.loans = loans;
        this.admissionService = admissionService;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public BookResponse createBook(BookRequest request) {
        School school = access.requireSchool();
        Book book = new Book();
        book.setSchool(school);
        book.setTitle(request.title().trim());
        book.setAuthor(blank(request.author()));
        book.setIsbn(blank(request.isbn()));
        book.setPublisher(blank(request.publisher()));
        book.setCategory(blank(request.category()));
        book.setActive(true);
        books.save(book);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "book", book.getId());
        return toBook(book);
    }

    @Transactional(readOnly = true)
    public List<BookResponse> listBooks() {
        return books.findBySchoolIdAndActiveTrueOrderByTitleAsc(access.requireSchool().getId()).stream().map(this::toBook).toList();
    }

    @Transactional
    public long addCopy(Long bookId, CopyRequest request) {
        Book book = requireBook(bookId);
        BookCopy copy = new BookCopy();
        copy.setSchool(book.getSchool());
        copy.setBook(book);
        copy.setCopyCode(request.copyCode().trim());
        copy.setStatus("AVAILABLE");
        copies.save(copy);
        auditService.record(book.getSchool().getId(), access.actor().getId(), "CREATE", "book_copy", copy.getId());
        return copy.getId();
    }

    @Transactional
    public void deactivate(Long bookId) {
        Book book = requireBook(bookId);
        book.setActive(false);
    }

    @Transactional
    public void saveRules(RuleRequest request) {
        if (request.loanDays() < 0 || request.finePerDay().signum() < 0) {
            throw ApiException.badRequest("The library rule must be zero or more");
        }
        School school = access.requireSchool();
        school.setLoanDays(request.loanDays());
        school.setFinePerDay(request.finePerDay());
    }

    @Transactional
    public LoanResponse issue(LoanRequest request) {
        School school = access.requireSchool();
        BookCopy copy = copies.findById(request.copyId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Copy not found"));
        if (!copy.getBook().isActive() || !"AVAILABLE".equals(copy.getStatus())) {
            throw ApiException.badRequest("That copy is not available");
        }
        Student student = entityManager.find(Student.class, request.studentId());
        if (student == null || !student.getSchool().getId().equals(school.getId())) {
            throw ApiException.notFound("Student not found");
        }
        LocalDate today = LocalDate.now();
        BookLoan loan = new BookLoan();
        loan.setCopy(copy);
        loan.setStudent(student);
        loan.setIssuedOn(today);
        loan.setDueOn(today.plusDays(school.getLoanDays()));
        loan.setFineAmount(BigDecimal.ZERO);
        copy.setStatus("ISSUED");
        loans.save(loan);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "book_loan", loan.getId());
        return toLoan(loan, school);
    }

    @Transactional
    public LoanResponse giveBack(Long loanId) {
        School school = access.requireSchool();
        BookLoan loan = loans.findById(loanId)
                .filter(item -> item.getCopy().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Loan not found"));
        if (loan.getReturnedOn() != null) {
            return toLoan(loan, school);
        }
        loan.setReturnedOn(LocalDate.now());
        loan.setFineAmount(calculate(loan, school, loan.getReturnedOn()));
        loan.getCopy().setStatus("AVAILABLE");
        auditService.record(school.getId(), access.actor().getId(), "UPDATE", "book_loan", loan.getId());
        return toLoan(loan, school);
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> history(Long studentId) {
        Student student = visibleStudent(studentId);
        School school = student.getSchool();
        return loans.findByStudentIdOrderByIssuedOnDesc(student.getId()).stream().map(loan -> toLoan(loan, school)).toList();
    }

    private Student visibleStudent(Long studentId) {
        if (access.has("library.manage")) {
            Student student = entityManager.find(Student.class, studentId);
            if (student == null || !student.getSchool().getId().equals(access.requireSchool().getId())) {
                throw ApiException.notFound("Student not found");
            }
            return student;
        }
        return admissionService.requireOwnChild(studentId);
    }

    private Book requireBook(Long id) {
        School school = access.requireSchool();
        return books.findById(id)
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Book not found"));
    }

    private LoanResponse toLoan(BookLoan loan, School school) {
        LocalDate asOf = loan.getReturnedOn() == null ? LocalDate.now() : loan.getReturnedOn();
        BigDecimal fine = loan.getReturnedOn() == null ? calculate(loan, school, asOf) : loan.getFineAmount();
        return new LoanResponse(loan.getId(), loan.getStudent().getId(), loan.getCopy().getBook().getTitle(), loan.getCopy().getCopyCode(), loan.getIssuedOn(), loan.getDueOn(), loan.getReturnedOn(), fine);
    }

    private BigDecimal calculate(BookLoan loan, School school, LocalDate asOf) {
        long days = ChronoUnit.DAYS.between(loan.getDueOn(), asOf);
        if (days <= 0) {
            return BigDecimal.ZERO;
        }
        return school.getFinePerDay().multiply(BigDecimal.valueOf(days));
    }

    private BookResponse toBook(Book book) {
        return new BookResponse(book.getId(), book.getTitle(), book.getAuthor(), book.getIsbn(), book.isActive());
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
