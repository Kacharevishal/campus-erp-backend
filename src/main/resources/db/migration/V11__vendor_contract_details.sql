-- Vendor and contract detail fields for create forms

ALTER TABLE vendors
    ADD COLUMN vendor_type VARCHAR(20) NOT NULL DEFAULT 'COMPANY',
    ADD COLUMN contact_person VARCHAR(200),
    ADD COLUMN city VARCHAR(100),
    ADD COLUMN state VARCHAR(100),
    ADD COLUMN pin_code VARCHAR(20),
    ADD COLUMN category VARCHAR(30) NOT NULL DEFAULT 'OTHER',
    ADD COLUMN email VARCHAR(200),
    ADD COLUMN pan VARCHAR(20),
    ADD COLUMN gstin VARCHAR(30),
    ADD COLUMN bank_account_name VARCHAR(200),
    ADD COLUMN bank_account_no VARCHAR(50),
    ADD COLUMN ifsc VARCHAR(20),
    ADD COLUMN payment_terms VARCHAR(500);

ALTER TABLE vendors
    ADD CONSTRAINT vendors_type_check CHECK (vendor_type IN ('INDIVIDUAL', 'COMPANY')),
    ADD CONSTRAINT vendors_category_check CHECK (category IN ('TRANSPORT', 'SECURITY', 'HOUSEKEEPING', 'SUPPLIES', 'OTHER'));

ALTER TABLE vendor_contracts
    ADD COLUMN contract_number VARCHAR(50),
    ADD COLUMN title VARCHAR(200),
    ADD COLUMN responsible_employee_id BIGINT REFERENCES employees (id);

UPDATE vendor_contracts
SET contract_number = 'VC-' || id::text,
    title = COALESCE(NULLIF(TRIM(scope), ''), service_type || ' contract')
WHERE contract_number IS NULL;

UPDATE vendor_contracts SET status = 'EXPIRED' WHERE status = 'ENDED';

ALTER TABLE vendor_contracts
    ALTER COLUMN contract_number SET NOT NULL,
    ALTER COLUMN title SET NOT NULL;

ALTER TABLE vendor_contracts
    DROP CONSTRAINT IF EXISTS vendor_contracts_status_check;

ALTER TABLE vendor_contracts
    ADD CONSTRAINT vendor_contracts_status_check
        CHECK (status IN ('DRAFT', 'PENDING_APPROVAL', 'ACTIVE', 'EXPIRED', 'TERMINATED'));

ALTER TABLE vendor_contracts
    ADD CONSTRAINT vendor_contracts_number_per_school UNIQUE (school_id, contract_number);
