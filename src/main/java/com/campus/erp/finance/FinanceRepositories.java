package com.campus.erp.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface FeeHeadRepository extends JpaRepository<FeeHead, Long> {
    List<FeeHead> findBySchoolIdOrderByNameAsc(Long schoolId);
}

interface FeePlanRepository extends JpaRepository<FeePlan, Long> {
    List<FeePlan> findByAcademicYear_School_IdOrderByNameAsc(Long schoolId);
}

interface FeePlanItemRepository extends JpaRepository<FeePlanItem, Long> {
    List<FeePlanItem> findByFeePlanId(Long feePlanId);
}

interface ConcessionRepository extends JpaRepository<Concession, Long> {
    List<Concession> findByStudentId(Long studentId);
}

interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByStudentIdAndFeePlanId(Long studentId, Long feePlanId);
    List<Invoice> findByStudentId(Long studentId);
    List<Invoice> findByFeePlan_AcademicYear_School_Id(Long schoolId);
}

interface InvoiceLineRepository extends JpaRepository<InvoiceLine, Long> {
    List<InvoiceLine> findByInvoiceId(Long invoiceId);
}

interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    List<Receipt> findByInvoiceId(Long invoiceId);
    Optional<Receipt> findByGatewayRef(String gatewayRef);
}

interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {
    Optional<PaymentAttempt> findByGatewayRef(String gatewayRef);
}

interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findByReceiptId(Long receiptId);
}

interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findBySchoolIdOrderBySpentOnDesc(Long schoolId);
}
