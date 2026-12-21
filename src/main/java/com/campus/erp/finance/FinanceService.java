package com.campus.erp.finance;

import com.campus.erp.academic.AcademicYear;
import com.campus.erp.academic.AcademicYearRepository;
import com.campus.erp.academic.SchoolClass;
import com.campus.erp.academic.SchoolClassRepository;
import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Enrollment;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.config.CampusProperties;
import com.campus.erp.finance.FinanceDtos.ConfirmRequest;
import com.campus.erp.finance.FinanceDtos.ConcessionRequest;
import com.campus.erp.finance.FinanceDtos.DefaulterResponse;
import com.campus.erp.finance.FinanceDtos.ExpenseRequest;
import com.campus.erp.finance.FinanceDtos.ExpenseResponse;
import com.campus.erp.finance.FinanceDtos.HeadRequest;
import com.campus.erp.finance.FinanceDtos.HeadResponse;
import com.campus.erp.finance.FinanceDtos.InvoiceResponse;
import com.campus.erp.finance.FinanceDtos.PayRequest;
import com.campus.erp.finance.FinanceDtos.PayStartResponse;
import com.campus.erp.finance.FinanceDtos.PlanItem;
import com.campus.erp.finance.FinanceDtos.PlanRequest;
import com.campus.erp.finance.FinanceDtos.PlanResponse;
import com.campus.erp.finance.FinanceDtos.ReceiptRequest;
import com.campus.erp.finance.FinanceDtos.ReceiptResponse;
import com.campus.erp.finance.FinanceDtos.RefundRequest;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import com.campus.erp.school.SchoolRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class FinanceService {

    private final FeeHeadRepository heads;
    private final FeePlanRepository plans;
    private final FeePlanItemRepository items;
    private final ConcessionRepository concessions;
    private final InvoiceRepository invoices;
    private final InvoiceLineRepository lines;
    private final ReceiptRepository receipts;
    private final PaymentAttemptRepository attempts;
    private final RefundRepository refunds;
    private final ExpenseRepository expenses;
    private final AcademicYearRepository years;
    private final SchoolClassRepository classes;
    private final UserAccountRepository users;
    private final SchoolRepository schools;
    private final AdmissionService admissionService;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;
    private final CampusProperties properties;

    public FinanceService(
            FeeHeadRepository heads,
            FeePlanRepository plans,
            FeePlanItemRepository items,
            ConcessionRepository concessions,
            InvoiceRepository invoices,
            InvoiceLineRepository lines,
            ReceiptRepository receipts,
            PaymentAttemptRepository attempts,
            RefundRepository refunds,
            ExpenseRepository expenses,
            AcademicYearRepository years,
            SchoolClassRepository classes,
            UserAccountRepository users,
            SchoolRepository schools,
            AdmissionService admissionService,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager,
            CampusProperties properties) {
        this.heads = heads;
        this.plans = plans;
        this.items = items;
        this.concessions = concessions;
        this.invoices = invoices;
        this.lines = lines;
        this.receipts = receipts;
        this.attempts = attempts;
        this.refunds = refunds;
        this.expenses = expenses;
        this.years = years;
        this.classes = classes;
        this.users = users;
        this.schools = schools;
        this.admissionService = admissionService;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
        this.properties = properties;
    }

    @Transactional
    public HeadResponse createHead(HeadRequest request) {
        School school = access.requireSchool();
        FeeHead head = new FeeHead();
        head.setSchool(school);
        head.setName(request.name().trim());
        heads.save(head);
        audit(school, "fee_head", head.getId());
        return new HeadResponse(head.getId(), head.getName());
    }

    @Transactional(readOnly = true)
    public List<HeadResponse> listHeads() {
        return heads.findBySchoolIdOrderByNameAsc(access.requireSchool().getId()).stream()
                .map(head -> new HeadResponse(head.getId(), head.getName())).toList();
    }

    @Transactional
    public PlanResponse createPlan(PlanRequest request) {
        School school = access.requireSchool();
        AcademicYear year = years.findById(request.academicYearId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Academic year not found"));
        SchoolClass schoolClass = classes.findById(request.classId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Class not found"));
        FeePlan plan = new FeePlan();
        plan.setAcademicYear(year);
        plan.setSchoolClass(schoolClass);
        plan.setName(request.name().trim());
        plans.save(plan);
        for (PlanItem item : request.items()) {
            FeeHead head = heads.findById(item.feeHeadId())
                    .filter(candidate -> candidate.getSchool().getId().equals(school.getId()))
                    .orElseThrow(() -> ApiException.notFound("Fee head not found"));
            FeePlanItem row = new FeePlanItem();
            row.setFeePlan(plan);
            row.setFeeHead(head);
            row.setAmount(item.amount());
            items.save(row);
        }
        audit(school, "fee_plan", plan.getId());
        return new PlanResponse(plan.getId(), plan.getName(), schoolClass.getId(), year.getId());
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> listPlans() {
        return plans.findByAcademicYear_School_IdOrderByNameAsc(access.requireSchool().getId()).stream()
                .map(plan -> new PlanResponse(plan.getId(), plan.getName(), plan.getSchoolClass().getId(), plan.getAcademicYear().getId()))
                .toList();
    }

    @Transactional
    public void addConcession(ConcessionRequest request) {
        School school = access.requireSchool();
        Student student = admissionService.requireVisibleStudent(request.studentId());
        FeePlanItem item = items.findById(request.feePlanItemId())
                .filter(candidate -> candidate.getFeePlan().getAcademicYear().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Fee plan item not found"));
        if (request.amount().compareTo(item.getAmount()) > 0) {
            throw ApiException.badRequest("Concession cannot exceed the fee plan item amount");
        }
        Concession concession = new Concession();
        concession.setStudent(student);
        concession.setFeePlanItem(item);
        concession.setAmount(request.amount());
        concessions.save(concession);
        audit(school, "concession", concession.getId());
    }

    @Transactional
    public int generateInvoices(Long planId, java.time.LocalDate dueDate) {
        School school = access.requireSchool();
        FeePlan plan = requirePlan(planId, school.getId());
        List<FeePlanItem> planItems = items.findByFeePlanId(plan.getId());
        List<Enrollment> enrolled = entityManager.createQuery("""
                        select e from Enrollment e
                        where e.academicYear.id = :yearId
                          and e.section.schoolClass.id = :classId
                          and e.status = 'ACTIVE'
                        """, Enrollment.class)
                .setParameter("yearId", plan.getAcademicYear().getId())
                .setParameter("classId", plan.getSchoolClass().getId())
                .getResultList();
        int created = 0;
        for (Enrollment enrollment : enrolled) {
            if (invoices.findByStudentIdAndFeePlanId(enrollment.getStudent().getId(), plan.getId()).isPresent()) {
                continue;
            }
            Invoice invoice = new Invoice();
            invoice.setStudent(enrollment.getStudent());
            invoice.setFeePlan(plan);
            invoice.setDueDate(dueDate);
            invoice.setStatus("OPEN");
            invoices.save(invoice);
            for (FeePlanItem item : planItems) {
                InvoiceLine line = new InvoiceLine();
                line.setInvoice(invoice);
                line.setFeeHead(item.getFeeHead());
                line.setAmount(item.getAmount());
                lines.save(line);
            }
            audit(school, "invoice", invoice.getId());
            created++;
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoices(Long studentId) {
        if (access.has("fees.plan") || access.has("fees.collect") || (access.has("fees.read") && !access.hasRole("STUDENT") && !access.hasRole("PARENT"))) {
            School school = access.requireSchool();
            List<Invoice> rows = studentId == null
                    ? invoices.findByFeePlan_AcademicYear_School_Id(school.getId())
                    : admissionService.requireVisibleStudent(studentId).getId().equals(studentId)
                    ? invoices.findByStudentId(studentId)
                    : List.of();
            return rows.stream().filter(invoice -> invoice.getStudent().getSchool().getId().equals(school.getId())).map(this::invoiceResponse).toList();
        }
        Student student = admissionService.requireOwnChild(studentId);
        return invoices.findByStudentId(student.getId()).stream().map(this::invoiceResponse).toList();
    }

    @Transactional
    public ReceiptResponse collect(Long invoiceId, ReceiptRequest request) {
        Invoice invoice = requireInvoice(invoiceId, access.requireSchool().getId());
        return writeReceipt(invoice, request.amount(), request.method().trim().toUpperCase(Locale.ROOT), null, access.actor().getId());
    }

    @Transactional
    public PayStartResponse startPayment(Long invoiceId, PayRequest request) {
        if (!access.hasRole("PARENT")) {
            throw ApiException.notFound("Invoice not found");
        }
        Invoice invoice = invoices.findById(invoiceId).orElseThrow(() -> ApiException.notFound("Invoice not found"));
        admissionService.requireOwnChild(invoice.getStudent().getId());
        BigDecimal due = outstanding(invoice);
        if (request.amount().compareTo(due) > 0) {
            throw ApiException.badRequest("Payment cannot exceed the outstanding amount");
        }
        PaymentAttempt attempt = new PaymentAttempt();
        attempt.setInvoice(invoice);
        attempt.setAmount(request.amount());
        attempt.setGatewayRef(UUID.randomUUID().toString());
        attempt.setStatus("PENDING");
        attempts.save(attempt);
        return new PayStartResponse(attempt.getGatewayRef(), attempt.getAmount());
    }

    @Transactional
    public ReceiptResponse confirm(ConfirmRequest request) {
        String expected = sign(request.gatewayRef());
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), request.signature().getBytes(StandardCharsets.UTF_8))) {
            throw ApiException.unauthorized("Payment confirmation was rejected");
        }
        PaymentAttempt attempt = attempts.findByGatewayRef(request.gatewayRef()).orElseThrow(() -> ApiException.notFound("Payment not found"));
        if ("CONFIRMED".equals(attempt.getStatus())) {
            return receipts.findByGatewayRef(request.gatewayRef())
                    .map(receipt -> new ReceiptResponse(receipt.getId(), receipt.getAmount(), receipt.getMethod()))
                    .orElseThrow(() -> ApiException.notFound("Payment not found"));
        }
        attempt.setStatus("CONFIRMED");
        ReceiptResponse response = writeReceipt(attempt.getInvoice(), attempt.getAmount(), "GATEWAY", attempt.getGatewayRef(), null);
        return response;
    }

    @Transactional
    public void refund(Long receiptId, RefundRequest request) {
        School school = access.requireSchool();
        Receipt receipt = receipts.findById(receiptId)
                .filter(item -> item.getInvoice().getStudent().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Receipt not found"));
        BigDecimal alreadyRefunded = refunds.findByReceiptId(receipt.getId()).stream()
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refundable = receipt.getAmount().subtract(alreadyRefunded);
        if (request.amount().compareTo(refundable) > 0) {
            throw ApiException.badRequest("Refund cannot exceed the remaining receipt balance");
        }
        BigDecimal limit = school.getRefundApprovalLimit() == null ? BigDecimal.ZERO : school.getRefundApprovalLimit();
        if (request.amount().compareTo(limit) >= 0 && !access.hasRole("PRINCIPAL")) {
            throw ApiException.badRequest("The principal must approve this refund");
        }
        UserAccount approver = users.findById(access.actor().getId()).orElseThrow();
        Refund refund = new Refund();
        refund.setReceipt(receipt);
        refund.setAmount(request.amount());
        refund.setReason(request.reason().trim());
        refund.setApprovedBy(approver);
        refunds.save(refund);
        refreshStatus(receipt.getInvoice());
        audit(school, "refund", refund.getId());
    }

    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request) {
        School school = access.requireSchool();
        Expense expense = new Expense();
        expense.setSchool(school);
        expense.setCategory(request.category().trim());
        expense.setAmount(request.amount());
        expense.setSpentOn(request.spentOn());
        expenses.save(expense);
        audit(school, "expense", expense.getId());
        return new ExpenseResponse(expense.getId(), expense.getCategory(), expense.getAmount(), expense.getSpentOn());
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listExpenses() {
        return expenses.findBySchoolIdOrderBySpentOnDesc(access.requireSchool().getId()).stream()
                .map(expense -> new ExpenseResponse(expense.getId(), expense.getCategory(), expense.getAmount(), expense.getSpentOn()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DefaulterResponse> defaulters() {
        School school = access.requireSchool();
        LocalDate today = LocalDate.now();
        return invoices.findByFeePlan_AcademicYear_School_Id(school.getId()).stream()
                .filter(invoice -> invoice.getDueDate().isBefore(today))
                .map(invoice -> new DefaulterResponse(
                        invoice.getStudent().getId(),
                        invoice.getStudent().getName(),
                        invoice.getStudent().getAdmissionNo(),
                        outstanding(invoice)))
                .filter(row -> row.outstanding().signum() > 0)
                .toList();
    }

    @Transactional
    public void setRefundLimit(BigDecimal amount) {
        if (!access.hasRole("SCHOOL_ADMIN")) {
            throw ApiException.notFound("School not found");
        }
        School school = access.requireSchool();
        school.setRefundApprovalLimit(amount);
        schools.save(school);
        audit(school, "school", school.getId());
    }

    public BigDecimal duesForActiveYear(Long schoolId) {
        return invoices.findByFeePlan_AcademicYear_School_Id(schoolId).stream()
                .filter(invoice -> invoice.getFeePlan().getAcademicYear().getStatus() == AcademicYear.Status.ACTIVE)
                .map(this::outstanding)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private ReceiptResponse writeReceipt(Invoice invoice, BigDecimal amount, String method, String gatewayRef, Long userId) {
        if (!List.of("CASH", "UPI", "GATEWAY").contains(method)) {
            throw ApiException.badRequest("Method must be CASH, UPI, or GATEWAY");
        }
        if (amount.signum() <= 0) {
            throw ApiException.badRequest("Amount must be greater than zero");
        }
        BigDecimal due = outstanding(invoice);
        if (amount.compareTo(due) > 0) {
            throw ApiException.badRequest("Receipt cannot exceed the outstanding amount");
        }
        Receipt receipt = new Receipt();
        receipt.setInvoice(invoice);
        receipt.setAmount(amount);
        receipt.setMethod(method);
        receipt.setGatewayRef(gatewayRef);
        if (userId != null) {
            receipt.setReceivedBy(users.findById(userId).orElse(null));
        }
        receipts.save(receipt);
        refreshStatus(invoice);
        auditService.record(invoice.getStudent().getSchool().getId(), userId, "CREATE", "receipt", receipt.getId());
        return new ReceiptResponse(receipt.getId(), receipt.getAmount(), receipt.getMethod());
    }

    private void refreshStatus(Invoice invoice) {
        BigDecimal due = outstanding(invoice);
        if (due.signum() <= 0) {
            invoice.setStatus("PAID");
        } else if (paid(invoice).signum() > 0) {
            invoice.setStatus("PARTIAL");
        } else {
            invoice.setStatus("OPEN");
        }
    }

    private BigDecimal outstanding(Invoice invoice) {
        BigDecimal billed = lines.findByInvoiceId(invoice.getId()).stream().map(InvoiceLine::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal concession = concessions.findByStudentId(invoice.getStudent().getId()).stream()
                .filter(item -> item.getFeePlanItem().getFeePlan().getId().equals(invoice.getFeePlan().getId()))
                .map(Concession::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refunded = receipts.findByInvoiceId(invoice.getId()).stream()
                .flatMap(receipt -> refunds.findByReceiptId(receipt.getId()).stream())
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return billed.subtract(concession).subtract(paid(invoice)).add(refunded);
    }

    private BigDecimal paid(Invoice invoice) {
        return receipts.findByInvoiceId(invoice.getId()).stream().map(Receipt::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Invoice requireInvoice(Long id, Long schoolId) {
        return invoices.findById(id)
                .filter(invoice -> invoice.getStudent().getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Invoice not found"));
    }

    private FeePlan requirePlan(Long id, Long schoolId) {
        return plans.findById(id)
                .filter(plan -> plan.getAcademicYear().getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Fee plan not found"));
    }

    private InvoiceResponse invoiceResponse(Invoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getStudent().getId(), invoice.getStudent().getName(), invoice.getDueDate(), invoice.getStatus(), outstanding(invoice));
    }

    private void audit(School school, String type, Long id) {
        auditService.record(school.getId(), access.actor().getId(), "CREATE", type, id);
    }

    private String sign(String gatewayRef) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getGateway().getSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(gatewayRef.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not sign the payment", exception);
        }
    }

    public String signatureFor(String gatewayRef) {
        return sign(gatewayRef);
    }
}
