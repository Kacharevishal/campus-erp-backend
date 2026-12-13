package com.campus.erp.finance;

import com.campus.erp.finance.FinanceDtos.ConfirmRequest;
import com.campus.erp.finance.FinanceDtos.ConcessionRequest;
import com.campus.erp.finance.FinanceDtos.DefaulterResponse;
import com.campus.erp.finance.FinanceDtos.ExpenseRequest;
import com.campus.erp.finance.FinanceDtos.ExpenseResponse;
import com.campus.erp.finance.FinanceDtos.HeadRequest;
import com.campus.erp.finance.FinanceDtos.HeadResponse;
import com.campus.erp.finance.FinanceDtos.InvoiceResponse;
import com.campus.erp.finance.FinanceDtos.LimitRequest;
import com.campus.erp.finance.FinanceDtos.PayRequest;
import com.campus.erp.finance.FinanceDtos.PayStartResponse;
import com.campus.erp.finance.FinanceDtos.PlanRequest;
import com.campus.erp.finance.FinanceDtos.PlanResponse;
import com.campus.erp.finance.FinanceDtos.ReceiptRequest;
import com.campus.erp.finance.FinanceDtos.ReceiptResponse;
import com.campus.erp.finance.FinanceDtos.RefundRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @PostMapping("/fee-heads")
    @PreAuthorize("hasAuthority('fees.plan')")
    public HeadResponse createHead(@Valid @RequestBody HeadRequest request) {
        return financeService.createHead(request);
    }

    @GetMapping("/fee-heads")
    @PreAuthorize("hasAuthority('fees.plan')")
    public List<HeadResponse> listHeads() {
        return financeService.listHeads();
    }

    @PostMapping("/fee-plans")
    @PreAuthorize("hasAuthority('fees.plan')")
    public PlanResponse createPlan(@Valid @RequestBody PlanRequest request) {
        return financeService.createPlan(request);
    }

    @GetMapping("/fee-plans")
    @PreAuthorize("hasAuthority('fees.plan')")
    public List<PlanResponse> listPlans() {
        return financeService.listPlans();
    }

    @PostMapping("/concessions")
    @PreAuthorize("hasAuthority('fees.plan')")
    public ResponseEntity<Void> concession(@Valid @RequestBody ConcessionRequest request) {
        financeService.addConcession(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/fee-plans/{id}/invoices")
    @PreAuthorize("hasAuthority('fees.plan')")
    public Map<String, Integer> generate(@PathVariable Long id, @Valid @RequestBody FinanceDtos.GenerateRequest request) {
        return Map.of("created", financeService.generateInvoices(id, request.dueDate()));
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyAuthority('fees.read','fees.plan','fees.collect')")
    public List<InvoiceResponse> invoices(@RequestParam(required = false) Long studentId) {
        return financeService.listInvoices(studentId);
    }

    @PostMapping("/invoices/{id}/receipts")
    @PreAuthorize("hasAuthority('fees.collect')")
    public ReceiptResponse collect(@PathVariable Long id, @Valid @RequestBody ReceiptRequest request) {
        return financeService.collect(id, request);
    }

    @PostMapping("/invoices/{id}/payments")
    @PreAuthorize("hasAuthority('fees.read')")
    public PayStartResponse start(@PathVariable Long id, @Valid @RequestBody PayRequest request) {
        return financeService.startPayment(id, request);
    }

    @PostMapping("/payments/confirm")
    public ReceiptResponse confirm(@Valid @RequestBody ConfirmRequest request) {
        return financeService.confirm(request);
    }

    @PostMapping("/receipts/{id}/refunds")
    @PreAuthorize("hasAuthority('fees.refund')")
    public ResponseEntity<Void> refund(@PathVariable Long id, @Valid @RequestBody RefundRequest request) {
        financeService.refund(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasAuthority('expenses.write')")
    public ExpenseResponse createExpense(@Valid @RequestBody ExpenseRequest request) {
        return financeService.createExpense(request);
    }

    @GetMapping("/expenses")
    @PreAuthorize("hasAuthority('expenses.write')")
    public List<ExpenseResponse> listExpenses() {
        return financeService.listExpenses();
    }

    @GetMapping("/fees/defaulters")
    @PreAuthorize("hasAnyAuthority('fees.plan','fees.collect')")
    public List<DefaulterResponse> defaulters() {
        return financeService.defaulters();
    }

    @PutMapping("/school-settings/refund-limit")
    @PreAuthorize("hasRole('SCHOOL_ADMIN')")
    public ResponseEntity<Void> limit(@Valid @RequestBody LimitRequest request) {
        financeService.setRefundLimit(request.amount());
        return ResponseEntity.noContent().build();
    }
}
