package com.campus.erp.vendor;

import com.campus.erp.vendor.VendorDtos.ContractRequest;
import com.campus.erp.vendor.VendorDtos.ContractResponse;
import com.campus.erp.vendor.VendorDtos.InvoiceRequest;
import com.campus.erp.vendor.VendorDtos.InvoiceResponse;
import com.campus.erp.vendor.VendorDtos.PaymentRequest;
import com.campus.erp.vendor.VendorDtos.VendorRequest;
import com.campus.erp.vendor.VendorDtos.VendorResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class VendorController {

    private final VendorService vendorService;

    public VendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @PostMapping("/vendors")
    @PreAuthorize("hasAuthority('contracts.manage')")
    public VendorResponse createVendor(@Valid @RequestBody VendorRequest request) {
        return vendorService.createVendor(request);
    }

    @GetMapping("/vendors")
    @PreAuthorize("hasAnyAuthority('contracts.manage','transport.manage')")
    public List<VendorResponse> listVendors() {
        return vendorService.listVendors();
    }

    @PostMapping("/vendor-contracts")
    @PreAuthorize("hasAuthority('contracts.manage')")
    public ContractResponse createContract(@Valid @RequestBody ContractRequest request) {
        return vendorService.createContract(request);
    }

    @PostMapping("/vendor-contracts/{id}/document")
    @PreAuthorize("hasAuthority('contracts.manage')")
    public ResponseEntity<Void> attachDocument(@PathVariable Long id, @RequestParam MultipartFile file) {
        vendorService.attachContractDocument(id, file);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/vendor-contracts")
    @PreAuthorize("hasAnyAuthority('contracts.manage','contracts.invoice','contracts.read_own')")
    public List<ContractResponse> listContracts() {
        return vendorService.listContracts();
    }

    @PostMapping("/vendor-contracts/{id}/invoices")
    @PreAuthorize("hasAuthority('contracts.invoice')")
    public InvoiceResponse createInvoice(@PathVariable Long id, @Valid @RequestBody InvoiceRequest request) {
        return vendorService.createInvoice(id, request);
    }

    @GetMapping("/contract-invoices")
    @PreAuthorize("hasAnyAuthority('contracts.invoice','contracts.pay','contracts.manage','contracts.read_own')")
    public List<InvoiceResponse> listInvoices() {
        return vendorService.listInvoices();
    }

    @PostMapping("/contract-invoices/{id}/payments")
    @PreAuthorize("hasAuthority('contracts.pay')")
    public InvoiceResponse pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest request) {
        return vendorService.pay(id, request);
    }
}
