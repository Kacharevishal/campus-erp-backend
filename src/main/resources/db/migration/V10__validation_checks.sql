-- Batch 1: money positivity and fee-plan uniqueness protections.

ALTER TABLE fee_plan_items
    ADD CONSTRAINT fee_plan_items_amount_positive CHECK (amount > 0);

ALTER TABLE concessions
    ADD CONSTRAINT concessions_amount_positive CHECK (amount > 0);

ALTER TABLE invoice_lines
    ADD CONSTRAINT invoice_lines_amount_positive CHECK (amount > 0);

ALTER TABLE receipts
    ADD CONSTRAINT receipts_amount_positive CHECK (amount > 0);

ALTER TABLE payment_attempts
    ADD CONSTRAINT payment_attempts_amount_positive CHECK (amount > 0);

ALTER TABLE refunds
    ADD CONSTRAINT refunds_amount_positive CHECK (amount > 0);

ALTER TABLE expenses
    ADD CONSTRAINT expenses_amount_positive CHECK (amount > 0);

ALTER TABLE fee_plans
    ADD CONSTRAINT fee_plans_year_class_name_unique UNIQUE (academic_year_id, class_id, name);

ALTER TABLE schools
    ADD CONSTRAINT schools_refund_limit_non_negative CHECK (refund_approval_limit >= 0);
