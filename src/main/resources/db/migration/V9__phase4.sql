INSERT INTO permissions (code, description)
SELECT v.code, v.description
FROM (VALUES
    ('canteen.manage', 'Manage canteen menu and stock'),
    ('canteen.serve', 'Mark meals served')
) AS v(code, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

CREATE TABLE pay_periods (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    year_value INTEGER NOT NULL,
    month_value INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL,
    run_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    run_by BIGINT REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pay_periods_status_check CHECK (status IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT pay_periods_month_check CHECK (month_value BETWEEN 1 AND 12),
    CONSTRAINT pay_periods_year_check CHECK (year_value BETWEEN 2000 AND 2100),
    CONSTRAINT pay_periods_once UNIQUE (school_id, year_value, month_value)
);

CREATE TABLE salary_slips (
    id BIGSERIAL PRIMARY KEY,
    pay_period_id BIGINT NOT NULL REFERENCES pay_periods (id),
    school_id BIGINT NOT NULL REFERENCES schools (id),
    employee_id BIGINT NOT NULL REFERENCES employees (id),
    gross_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deduction_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    net_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT salary_slips_once UNIQUE (pay_period_id, employee_id)
);

CREATE INDEX salary_slips_employee_idx ON salary_slips (employee_id);
CREATE INDEX salary_slips_school_idx ON salary_slips (school_id);

CREATE TABLE salary_lines (
    id BIGSERIAL PRIMARY KEY,
    salary_slip_id BIGINT NOT NULL REFERENCES salary_slips (id) ON DELETE CASCADE,
    line_type VARCHAR(20) NOT NULL,
    code VARCHAR(40) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    CONSTRAINT salary_lines_type_check CHECK (line_type IN ('EARNING', 'DEDUCTION'))
);

CREATE TABLE counselling_sessions (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    counselor_employee_id BIGINT NOT NULL REFERENCES employees (id),
    scheduled_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL,
    notes_summary VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT counselling_sessions_status_check CHECK (status IN ('BOOKED', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX counselling_sessions_student_idx ON counselling_sessions (student_id);
CREATE INDEX counselling_sessions_school_idx ON counselling_sessions (school_id);

CREATE TABLE counselling_notes (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES counselling_sessions (id) ON DELETE CASCADE,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    body TEXT NOT NULL,
    shareable BOOLEAN NOT NULL DEFAULT FALSE,
    file_key VARCHAR(300),
    created_by BIGINT NOT NULL REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX counselling_notes_session_idx ON counselling_notes (session_id);

CREATE TABLE facility_tickets (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    building VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    raised_by BIGINT NOT NULL REFERENCES employees (id),
    closed_by BIGINT REFERENCES employees (id),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT facility_tickets_status_check CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED'))
);

CREATE INDEX facility_tickets_school_idx ON facility_tickets (school_id);

CREATE TABLE cleaning_schedules (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    area VARCHAR(200) NOT NULL,
    scheduled_on DATE NOT NULL,
    assigned_employee_id BIGINT REFERENCES employees (id),
    status VARCHAR(20) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT cleaning_schedules_status_check CHECK (status IN ('PLANNED', 'DONE', 'SKIPPED'))
);

CREATE INDEX cleaning_schedules_school_idx ON cleaning_schedules (school_id);

CREATE TABLE purchase_orders (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    vendor_id BIGINT NOT NULL REFERENCES vendors (id),
    category VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ordered_on DATE NOT NULL DEFAULT CURRENT_DATE,
    created_by BIGINT REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT purchase_orders_category_check CHECK (category IN ('BOOKS', 'UNIFORMS', 'STATIONERY')),
    CONSTRAINT purchase_orders_status_check CHECK (status IN ('DRAFT', 'ORDERED', 'RECEIVED', 'CANCELLED'))
);

CREATE INDEX purchase_orders_vendor_idx ON purchase_orders (vendor_id);
CREATE INDEX purchase_orders_school_idx ON purchase_orders (school_id);

CREATE TABLE purchase_order_lines (
    id BIGSERIAL PRIMARY KEY,
    purchase_order_id BIGINT NOT NULL REFERENCES purchase_orders (id) ON DELETE CASCADE,
    description VARCHAR(300) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL
);

CREATE TABLE canteen_items (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(200) NOT NULL,
    price NUMERIC(12, 2) NOT NULL DEFAULT 0,
    stock_qty NUMERIC(12, 2) NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT canteen_items_name_per_school UNIQUE (school_id, name)
);

CREATE TABLE meal_counts (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    canteen_item_id BIGINT REFERENCES canteen_items (id),
    served_on DATE NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL,
    recorded_by BIGINT NOT NULL REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX meal_counts_school_day_idx ON meal_counts (school_id, served_on);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('payroll.read', 'payroll.write')
WHERE r.code = 'PAYROLL_OFFICER'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'payroll.read'
WHERE r.code IN ('STAFF', 'HR_MANAGER')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('counselling.read', 'counselling.write', 'students.read')
WHERE r.code = 'COUNSELOR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'facilities.write'
WHERE r.code = 'FACILITY_STAFF'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('canteen.manage', 'canteen.serve')
WHERE r.code = 'CANTEEN_MANAGER'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'canteen.serve'
WHERE r.code = 'CANTEEN_STAFF'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('fees.read', 'audit.read')
WHERE r.code = 'AUDITOR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'contracts.read_own'
WHERE r.code = 'VENDOR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('facilities.write', 'contracts.manage')
WHERE r.code = 'SCHOOL_ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
