package com.campus.erp.vendor;

import com.campus.erp.audit.AuditService;
import com.campus.erp.common.ApiException;
import com.campus.erp.files.FileStore;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import com.campus.erp.vendor.VendorDtos.ContractRequest;
import com.campus.erp.vendor.VendorDtos.ContractResponse;
import com.campus.erp.vendor.VendorDtos.InvoiceRequest;
import com.campus.erp.vendor.VendorDtos.InvoiceResponse;
import com.campus.erp.vendor.VendorDtos.PaymentRequest;
import com.campus.erp.vendor.VendorDtos.VendorRequest;
import com.campus.erp.vendor.VendorDtos.VendorResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class VendorService {

    private static final Set<String> VENDOR_TYPES = Set.of("INDIVIDUAL", "COMPANY");
    private static final Set<String> VENDOR_CATEGORIES = Set.of("TRANSPORT", "SECURITY", "HOUSEKEEPING", "SUPPLIES", "OTHER");
    private static final Set<String> SERVICE_TYPES = Set.of("TRANSPORT", "SECURITY", "HOUSEKEEPING");
    private static final Set<String> CONTRACT_STATUSES = Set.of("DRAFT", "PENDING_APPROVAL", "ACTIVE", "EXPIRED", "TERMINATED");

    private final VendorRepository vendors;
    private final VendorContractRepository contracts;
    private final ContractInvoiceRepository invoices;
    private final ContractPaymentRepository payments;
    private final EmployeeRepository employees;
    private final FileStore files;
    private final AuditService auditService;
    private final SchoolAccess access;

    public VendorService(
            VendorRepository vendors,
            VendorContractRepository contracts,
            ContractInvoiceRepository invoices,
            ContractPaymentRepository payments,
            EmployeeRepository employees,
            FileStore files,
            AuditService auditService,
            SchoolAccess access) {
        this.vendors = vendors;
        this.contracts = contracts;
        this.invoices = invoices;
        this.payments = payments;
        this.employees = employees;
        this.files = files;
        this.auditService = auditService;
        this.access = access;
    }

    @Transactional
    public VendorResponse createVendor(VendorRequest request) {
        School school = access.requireSchool();
        String vendorType = request.vendorType().trim().toUpperCase(Locale.ROOT);
        if (!VENDOR_TYPES.contains(vendorType)) {
            throw ApiException.badRequest("Vendor type must be INDIVIDUAL or COMPANY");
        }
        String category = request.category().trim().toUpperCase(Locale.ROOT);
        if (!VENDOR_CATEGORIES.contains(category)) {
            throw ApiException.badRequest("Unknown vendor category");
        }
        Vendor vendor = new Vendor();
        vendor.setSchool(school);
        vendor.setVendorType(vendorType);
        vendor.setName(request.name().trim());
        vendor.setContactPerson(request.contactPerson().trim());
        vendor.setPhone(request.phone().trim());
        vendor.setAddress(request.address().trim());
        vendor.setCity(request.city().trim());
        vendor.setState(request.state().trim());
        vendor.setPinCode(request.pinCode().trim());
        vendor.setCategory(category);
        vendor.setEmail(blank(request.email()));
        vendor.setPan(blank(request.pan()));
        vendor.setGstin(blank(request.gstin()));
        vendor.setBankAccountName(blank(request.bankAccountName()));
        vendor.setBankAccountNo(blank(request.bankAccountNo()));
        vendor.setIfsc(blank(request.ifsc()));
        vendor.setPaymentTerms(blank(request.paymentTerms()));
        vendor.setStatus("ACTIVE");
        vendors.save(vendor);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "vendor", vendor.getId());
        return toVendor(vendor);
    }

    @Transactional(readOnly = true)
    public List<VendorResponse> listVendors() {
        return vendors.findBySchoolIdOrderByNameAsc(access.requireSchool().getId()).stream().map(this::toVendor).toList();
    }

    @Transactional
    public ContractResponse createContract(ContractRequest request) {
        School school = access.requireSchool();
        String type = request.serviceType().trim().toUpperCase(Locale.ROOT);
        if (!SERVICE_TYPES.contains(type)) {
            throw ApiException.badRequest("Unknown service type");
        }
        if (request.endDate().isBefore(request.startDate())) {
            throw ApiException.badRequest("End date must be on or after start date");
        }
        String status = request.status() == null || request.status().isBlank()
                ? "DRAFT"
                : request.status().trim().toUpperCase(Locale.ROOT);
        if (!CONTRACT_STATUSES.contains(status)) {
            throw ApiException.badRequest("Unknown contract status");
        }
        Vendor vendor = vendors.findById(request.vendorId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Vendor not found"));
        Employee responsible = employees.findById(request.responsibleEmployeeId())
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Responsible person not found"));

        VendorContract contract = new VendorContract();
        contract.setSchool(school);
        contract.setVendor(vendor);
        contract.setContractNumber(nextContractNumber(school.getId()));
        contract.setTitle(request.title().trim());
        contract.setServiceType(type);
        contract.setStartDate(request.startDate());
        contract.setEndDate(request.endDate());
        contract.setScope(request.description().trim());
        contract.setHireAmount(request.hireAmount());
        contract.setResponsibleEmployee(responsible);
        contract.setStatus(status);
        contracts.save(contract);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "vendor_contract", contract.getId());
        return toContract(contract);
    }

    @Transactional
    public void attachContractDocument(Long contractId, MultipartFile file) {
        VendorContract contract = requireManagedContract(contractId);
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!original.endsWith(".pdf")) {
            throw ApiException.badRequest("Upload a PDF document");
        }
        contract.setFileKey(files.save(file));
        contracts.save(contract);
        auditService.record(contract.getSchool().getId(), access.actor().getId(), "UPDATE", "vendor_contract", contract.getId());
    }

    @Transactional(readOnly = true)
    public List<ContractResponse> listContracts() {
        if (access.has("contracts.read_own") && !access.has("contracts.manage") && !access.has("contracts.invoice")) {
            Long vendorId = currentVendorId();
            return contracts.findByVendorIdOrderByIdDesc(vendorId).stream().map(this::toContract).toList();
        }
        return contracts.findBySchoolIdOrderByIdDesc(access.requireSchool().getId()).stream().map(this::toContract).toList();
    }

    @Transactional
    public InvoiceResponse createInvoice(Long contractId, InvoiceRequest request) {
        VendorContract contract = requireManagedContract(contractId);
        ContractInvoice invoice = new ContractInvoice();
        invoice.setContract(contract);
        invoice.setPeriodStart(request.periodStart());
        invoice.setPeriodEnd(request.periodEnd());
        invoice.setAmount(request.amount());
        invoice.setStatus("DUE");
        invoices.save(invoice);
        auditService.record(contract.getSchool().getId(), access.actor().getId(), "CREATE", "contract_invoice", invoice.getId());
        return toInvoice(invoice);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoices() {
        if (access.has("contracts.read_own") && !access.has("contracts.manage") && !access.has("contracts.pay") && !access.has("contracts.invoice")) {
            return invoices.findByContract_Vendor_IdOrderByIdDesc(currentVendorId()).stream().map(this::toInvoice).toList();
        }
        return invoices.findByContract_School_IdOrderByIdDesc(access.requireSchool().getId()).stream().map(this::toInvoice).toList();
    }

    @Transactional
    public InvoiceResponse pay(Long invoiceId, PaymentRequest request) {
        School school = access.requireSchool();
        ContractInvoice invoice = invoices.findById(invoiceId)
                .filter(item -> item.getContract().getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Invoice not found"));
        if ("PAID".equals(invoice.getStatus())) {
            return toInvoice(invoice);
        }
        Employee me = employees.findByUserId(access.actor().getId()).orElse(null);
        ContractPayment payment = new ContractPayment();
        payment.setInvoice(invoice);
        payment.setAmount(request.amount());
        payment.setPaidOn(request.paidOn());
        payment.setMethod(request.method().trim());
        payment.setPaidBy(me);
        payments.save(payment);
        invoice.setStatus("PAID");
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "contract_payment", payment.getId());
        return toInvoice(invoice);
    }

    public Long requireTransportContractId(Long id, Long schoolId) {
        return contracts.findById(id)
                .filter(item -> item.getSchool().getId().equals(schoolId) && "TRANSPORT".equals(item.getServiceType()))
                .map(VendorContract::getId)
                .orElseThrow(() -> ApiException.notFound("Contract not found"));
    }

    private String nextContractNumber(Long schoolId) {
        long seq = contracts.countBySchoolId(schoolId) + 1;
        int year = LocalDate.now().getYear();
        return String.format(Locale.ROOT, "VC-%d-%04d", year, seq);
    }

    private VendorContract requireManagedContract(Long id) {
        School school = access.requireSchool();
        return contracts.findById(id)
                .filter(item -> item.getSchool().getId().equals(school.getId()))
                .orElseThrow(() -> ApiException.notFound("Contract not found"));
    }

    private Long currentVendorId() {
        Employee me = employees.findByUserId(access.actor().getId())
                .orElseThrow(() -> ApiException.notFound("Vendor not found"));
        if (me.getVendorId() == null) {
            throw ApiException.notFound("Vendor not found");
        }
        return me.getVendorId();
    }

    private VendorResponse toVendor(Vendor vendor) {
        return new VendorResponse(
                vendor.getId(),
                vendor.getVendorType(),
                vendor.getName(),
                vendor.getContactPerson(),
                vendor.getPhone(),
                vendor.getAddress(),
                vendor.getCity(),
                vendor.getState(),
                vendor.getPinCode(),
                vendor.getCategory(),
                vendor.getEmail(),
                vendor.getPan(),
                vendor.getGstin(),
                vendor.getBankAccountName(),
                vendor.getBankAccountNo(),
                vendor.getIfsc(),
                vendor.getPaymentTerms(),
                vendor.getStatus());
    }

    private ContractResponse toContract(VendorContract contract) {
        Employee responsible = contract.getResponsibleEmployee();
        return new ContractResponse(
                contract.getId(),
                contract.getContractNumber(),
                contract.getTitle(),
                contract.getVendor().getId(),
                contract.getVendor().getName(),
                contract.getServiceType(),
                contract.getScope(),
                contract.getStartDate(),
                contract.getEndDate(),
                contract.getHireAmount(),
                responsible == null ? null : responsible.getId(),
                responsible == null ? null : responsible.getName(),
                contract.getStatus(),
                contract.getFileKey() != null && !contract.getFileKey().isBlank());
    }

    private InvoiceResponse toInvoice(ContractInvoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getContract().getId(), invoice.getPeriodStart(), invoice.getPeriodEnd(), invoice.getAmount(), invoice.getStatus());
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
