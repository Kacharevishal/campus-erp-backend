package com.campus.erp.vendor;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface VendorRepository extends JpaRepository<Vendor, Long> {
    List<Vendor> findBySchoolIdOrderByNameAsc(Long schoolId);
}

interface VendorContractRepository extends JpaRepository<VendorContract, Long> {
    List<VendorContract> findBySchoolIdOrderByIdDesc(Long schoolId);
    List<VendorContract> findByVendorIdOrderByIdDesc(Long vendorId);

    long countBySchoolId(Long schoolId);
}

interface ContractInvoiceRepository extends JpaRepository<ContractInvoice, Long> {
    List<ContractInvoice> findByContract_School_IdOrderByIdDesc(Long schoolId);
    List<ContractInvoice> findByContract_Vendor_IdOrderByIdDesc(Long vendorId);
}

interface ContractPaymentRepository extends JpaRepository<ContractPayment, Long> {
}
