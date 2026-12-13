package com.campus.erp.finance;

import com.campus.erp.academic.AcademicYear;
import com.campus.erp.academic.SchoolClass;
import com.campus.erp.admission.Student;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.school.School;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "fee_heads")
class FeeHead {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "school_id") private School school;
    @Column(nullable = false) private String name;
    public Long getId() { return id; }
    public School getSchool() { return school; }
    public void setSchool(School school) { this.school = school; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

@Entity
@Table(name = "fee_plans")
class FeePlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "academic_year_id") private AcademicYear academicYear;
    @ManyToOne(optional = false) @JoinColumn(name = "class_id") private SchoolClass schoolClass;
    @Column(nullable = false) private String name;
    public Long getId() { return id; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public void setAcademicYear(AcademicYear academicYear) { this.academicYear = academicYear; }
    public SchoolClass getSchoolClass() { return schoolClass; }
    public void setSchoolClass(SchoolClass schoolClass) { this.schoolClass = schoolClass; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

@Entity
@Table(name = "fee_plan_items")
class FeePlanItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "fee_plan_id") private FeePlan feePlan;
    @ManyToOne(optional = false) @JoinColumn(name = "fee_head_id") private FeeHead feeHead;
    @Column(nullable = false) private BigDecimal amount;
    public Long getId() { return id; }
    public FeePlan getFeePlan() { return feePlan; }
    public void setFeePlan(FeePlan feePlan) { this.feePlan = feePlan; }
    public FeeHead getFeeHead() { return feeHead; }
    public void setFeeHead(FeeHead feeHead) { this.feeHead = feeHead; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}

@Entity
@Table(name = "concessions")
class Concession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id") private Student student;
    @ManyToOne(optional = false) @JoinColumn(name = "fee_plan_item_id") private FeePlanItem feePlanItem;
    @Column(nullable = false) private BigDecimal amount;
    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public FeePlanItem getFeePlanItem() { return feePlanItem; }
    public void setFeePlanItem(FeePlanItem feePlanItem) { this.feePlanItem = feePlanItem; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}

@Entity
@Table(name = "invoices")
class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id") private Student student;
    @ManyToOne(optional = false) @JoinColumn(name = "fee_plan_id") private FeePlan feePlan;
    @Column(name = "due_date", nullable = false) private LocalDate dueDate;
    @Column(nullable = false) private String status;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @PrePersist void onCreate() { createdAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public FeePlan getFeePlan() { return feePlan; }
    public void setFeePlan(FeePlan feePlan) { this.feePlan = feePlan; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

@Entity
@Table(name = "invoice_lines")
class InvoiceLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "invoice_id") private Invoice invoice;
    @ManyToOne(optional = false) @JoinColumn(name = "fee_head_id") private FeeHead feeHead;
    @Column(nullable = false) private BigDecimal amount;
    public Long getId() { return id; }
    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice invoice) { this.invoice = invoice; }
    public FeeHead getFeeHead() { return feeHead; }
    public void setFeeHead(FeeHead feeHead) { this.feeHead = feeHead; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}

@Entity
@Table(name = "receipts")
class Receipt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "invoice_id") private Invoice invoice;
    @Column(nullable = false) private BigDecimal amount;
    @Column(nullable = false) private String method;
    @ManyToOne @JoinColumn(name = "received_by") private UserAccount receivedBy;
    @Column(name = "gateway_ref") private String gatewayRef;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @PrePersist void onCreate() { createdAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice invoice) { this.invoice = invoice; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public void setReceivedBy(UserAccount receivedBy) { this.receivedBy = receivedBy; }
    public String getGatewayRef() { return gatewayRef; }
    public void setGatewayRef(String gatewayRef) { this.gatewayRef = gatewayRef; }
}

@Entity
@Table(name = "payment_attempts")
class PaymentAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "invoice_id") private Invoice invoice;
    @Column(nullable = false) private BigDecimal amount;
    @Column(name = "gateway_ref", nullable = false) private String gatewayRef;
    @Column(nullable = false) private String status;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @PrePersist void onCreate() { createdAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice invoice) { this.invoice = invoice; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getGatewayRef() { return gatewayRef; }
    public void setGatewayRef(String gatewayRef) { this.gatewayRef = gatewayRef; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

@Entity
@Table(name = "refunds")
class Refund {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "receipt_id") private Receipt receipt;
    @Column(nullable = false) private BigDecimal amount;
    @Column(nullable = false) private String reason;
    @ManyToOne(optional = false) @JoinColumn(name = "approved_by") private UserAccount approvedBy;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @PrePersist void onCreate() { createdAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public void setReceipt(Receipt receipt) { this.receipt = receipt; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public void setReason(String reason) { this.reason = reason; }
    public void setApprovedBy(UserAccount approvedBy) { this.approvedBy = approvedBy; }
}

@Entity
@Table(name = "expenses")
class Expense {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "school_id") private School school;
    @Column(nullable = false) private String category;
    @Column(nullable = false) private BigDecimal amount;
    @Column(name = "spent_on", nullable = false) private LocalDate spentOn;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @PrePersist void onCreate() { createdAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public void setSchool(School school) { this.school = school; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDate getSpentOn() { return spentOn; }
    public void setSpentOn(LocalDate spentOn) { this.spentOn = spentOn; }
}
