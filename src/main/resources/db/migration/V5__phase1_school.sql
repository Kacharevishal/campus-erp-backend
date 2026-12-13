ALTER TABLE schools
    ADD COLUMN refund_approval_limit NUMERIC(12, 2) NOT NULL DEFAULT 0;

CREATE TABLE password_reset_codes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id),
    code_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE teachers (
    employee_id BIGINT PRIMARY KEY REFERENCES employees (id),
    qualification VARCHAR(200)
);

CREATE TABLE students (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    user_id BIGINT REFERENCES users (id),
    admission_no VARCHAR(50) NOT NULL,
    name VARCHAR(200) NOT NULL,
    wing VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    emergency_contact_name VARCHAR(200),
    emergency_contact_phone VARCHAR(30),
    photo_file_key VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT students_wing_check CHECK (wing IN ('SCHOOL', 'COLLEGE')),
    CONSTRAINT students_status_check CHECK (status IN ('ACTIVE', 'LEFT', 'ARCHIVED')),
    CONSTRAINT students_admission_per_school UNIQUE (school_id, admission_no)
);

CREATE TABLE parents (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    user_id BIGINT NOT NULL REFERENCES users (id),
    name VARCHAR(200) NOT NULL,
    phone VARCHAR(30),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE enquiries (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    applicant_name VARCHAR(200) NOT NULL,
    phone VARCHAR(30),
    notes TEXT,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT enquiries_status_check CHECK (status IN ('OPEN', 'CLOSED'))
);

CREATE TABLE applications (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    enquiry_id BIGINT REFERENCES enquiries (id),
    applicant_name VARCHAR(200) NOT NULL,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years (id),
    section_id BIGINT NOT NULL REFERENCES sections (id),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT applications_status_check CHECK (status IN ('SUBMITTED', 'ACCEPTED', 'ENROLLED', 'REJECTED'))
);

CREATE TABLE student_parents (
    student_id BIGINT NOT NULL REFERENCES students (id),
    parent_id BIGINT NOT NULL REFERENCES parents (id),
    relation VARCHAR(50) NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (student_id, parent_id)
);

CREATE TABLE student_documents (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT REFERENCES students (id),
    application_id BIGINT REFERENCES applications (id),
    doc_type VARCHAR(50) NOT NULL,
    file_key VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT student_documents_owner_check CHECK (student_id IS NOT NULL OR application_id IS NOT NULL)
);

CREATE TABLE enrollments (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students (id),
    section_id BIGINT NOT NULL REFERENCES sections (id),
    academic_year_id BIGINT NOT NULL REFERENCES academic_years (id),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT enrollments_status_check CHECK (status IN ('ACTIVE', 'PROMOTED', 'REPEATED', 'LEFT')),
    CONSTRAINT enrollments_one_per_year UNIQUE (student_id, academic_year_id)
);

CREATE TABLE attendance_sessions (
    id BIGSERIAL PRIMARY KEY,
    offering_id BIGINT NOT NULL REFERENCES offerings (id),
    session_date DATE NOT NULL,
    period SMALLINT NOT NULL,
    taken_by_employee_id BIGINT NOT NULL REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT attendance_sessions_once UNIQUE (offering_id, session_date, period)
);

CREATE TABLE attendance_marks (
    session_id BIGINT NOT NULL REFERENCES attendance_sessions (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    status VARCHAR(20) NOT NULL,
    PRIMARY KEY (session_id, student_id),
    CONSTRAINT attendance_marks_status_check CHECK (status IN ('present', 'absent', 'late', 'leave', 'late_join', 'not_available'))
);

CREATE TABLE homework (
    id BIGSERIAL PRIMARY KEY,
    offering_id BIGINT NOT NULL REFERENCES offerings (id),
    title VARCHAR(200) NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    file_key VARCHAR(200),
    created_by_employee_id BIGINT NOT NULL REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE homework_submissions (
    id BIGSERIAL PRIMARY KEY,
    homework_id BIGINT NOT NULL REFERENCES homework (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    file_key VARCHAR(200),
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT homework_submissions_once UNIQUE (homework_id, student_id)
);

CREATE TABLE materials (
    id BIGSERIAL PRIMARY KEY,
    offering_id BIGINT NOT NULL REFERENCES offerings (id),
    title VARCHAR(200) NOT NULL,
    file_key VARCHAR(200) NOT NULL,
    created_by_employee_id BIGINT NOT NULL REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE assessments (
    id BIGSERIAL PRIMARY KEY,
    offering_id BIGINT NOT NULL REFERENCES offerings (id),
    name VARCHAR(200) NOT NULL,
    max_marks NUMERIC(6, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT assessments_status_check CHECK (status IN ('DRAFT', 'RELEASED'))
);

CREATE TABLE scores (
    assessment_id BIGINT NOT NULL REFERENCES assessments (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    marks NUMERIC(6, 2) NOT NULL,
    PRIMARY KEY (assessment_id, student_id)
);

CREATE TABLE calendar_events (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    event_date DATE NOT NULL,
    kind VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT calendar_events_kind_check CHECK (kind IN ('HOLIDAY', 'EXAM', 'EVENT'))
);

CREATE TABLE fee_heads (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(150) NOT NULL,
    CONSTRAINT fee_heads_name_per_school UNIQUE (school_id, name)
);

CREATE TABLE fee_plans (
    id BIGSERIAL PRIMARY KEY,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years (id),
    class_id BIGINT NOT NULL REFERENCES classes (id),
    name VARCHAR(150) NOT NULL
);

CREATE TABLE fee_plan_items (
    id BIGSERIAL PRIMARY KEY,
    fee_plan_id BIGINT NOT NULL REFERENCES fee_plans (id),
    fee_head_id BIGINT NOT NULL REFERENCES fee_heads (id),
    amount NUMERIC(12, 2) NOT NULL,
    CONSTRAINT fee_plan_items_once UNIQUE (fee_plan_id, fee_head_id)
);

CREATE TABLE concessions (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students (id),
    fee_plan_item_id BIGINT NOT NULL REFERENCES fee_plan_items (id),
    amount NUMERIC(12, 2) NOT NULL
);

CREATE TABLE invoices (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students (id),
    fee_plan_id BIGINT NOT NULL REFERENCES fee_plans (id),
    due_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT invoices_status_check CHECK (status IN ('OPEN', 'PARTIAL', 'PAID')),
    CONSTRAINT invoices_once UNIQUE (student_id, fee_plan_id)
);

CREATE TABLE invoice_lines (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL REFERENCES invoices (id),
    fee_head_id BIGINT NOT NULL REFERENCES fee_heads (id),
    amount NUMERIC(12, 2) NOT NULL
);

CREATE TABLE receipts (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL REFERENCES invoices (id),
    amount NUMERIC(12, 2) NOT NULL,
    method VARCHAR(20) NOT NULL,
    received_by BIGINT REFERENCES users (id),
    gateway_ref VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT receipts_method_check CHECK (method IN ('CASH', 'UPI', 'GATEWAY'))
);

CREATE TABLE payment_attempts (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL REFERENCES invoices (id),
    amount NUMERIC(12, 2) NOT NULL,
    gateway_ref VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT payment_attempts_status_check CHECK (status IN ('PENDING', 'CONFIRMED'))
);

CREATE TABLE refunds (
    id BIGSERIAL PRIMARY KEY,
    receipt_id BIGINT NOT NULL REFERENCES receipts (id),
    amount NUMERIC(12, 2) NOT NULL,
    reason VARCHAR(300) NOT NULL,
    approved_by BIGINT NOT NULL REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE expenses (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    category VARCHAR(100) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    spent_on DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE notices (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    title VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    audience_type VARCHAR(20) NOT NULL,
    created_by BIGINT NOT NULL REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT notices_audience_check CHECK (audience_type IN ('SCHOOL', 'SECTION', 'ROLE', 'USERS'))
);

CREATE TABLE notice_targets (
    id BIGSERIAL PRIMARY KEY,
    notice_id BIGINT NOT NULL REFERENCES notices (id),
    section_id BIGINT REFERENCES sections (id),
    role_id BIGINT REFERENCES roles (id),
    user_id BIGINT REFERENCES users (id)
);

CREATE TABLE notice_files (
    id BIGSERIAL PRIMARY KEY,
    notice_id BIGINT NOT NULL REFERENCES notices (id),
    file_key VARCHAR(200) NOT NULL,
    file_name VARCHAR(200) NOT NULL
);

CREATE TABLE notification_deliveries (
    id BIGSERIAL PRIMARY KEY,
    notice_id BIGINT NOT NULL REFERENCES notices (id),
    user_id BIGINT NOT NULL REFERENCES users (id),
    channel VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT notification_deliveries_channel_check CHECK (channel IN ('IN_APP', 'SMS', 'EMAIL')),
    CONSTRAINT notification_deliveries_once UNIQUE (notice_id, user_id, channel)
);

CREATE TABLE school_menu_items (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    menu_group VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    sort_order INTEGER NOT NULL,
    file_key VARCHAR(200),
    body TEXT,
    CONSTRAINT school_menu_items_group_check CHECK (menu_group IN ('MENU', 'SUB_MENU'))
);

CREATE TABLE messages (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    owner_user_id BIGINT NOT NULL REFERENCES users (id),
    sender_user_id BIGINT NOT NULL REFERENCES users (id),
    folder VARCHAR(20) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT messages_folder_check CHECK (folder IN ('INBOX', 'SENT', 'TRASH', 'DRAFT'))
);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'students.read', 'students.write', 'parents.write', 'notices.publish'
)
WHERE r.code = 'SCHOOL_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'admissions.read', 'admissions.write', 'admissions.enroll', 'students.read'
)
WHERE r.code = 'ADMISSION_OFFICER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'attendance.read', 'results.read', 'fees.read', 'notices.publish', 'marks.publish', 'fees.refund', 'audit.read', 'admissions.read'
)
WHERE r.code = 'PRINCIPAL'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'attendance.read', 'results.read', 'fees.read', 'notices.publish'
)
WHERE r.code = 'VICE_PRINCIPAL'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'attendance.mark', 'attendance.read', 'homework.write', 'materials.write', 'marks.enter', 'messages.send'
)
WHERE r.code = 'TEACHER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('marks.publish')
WHERE r.code = 'CLASS_TEACHER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'attendance.read', 'results.read', 'fees.read', 'messages.send'
)
WHERE r.code IN ('STUDENT', 'PARENT')
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('fees.plan', 'expenses.write', 'fees.read')
WHERE r.code = 'ACCOUNTANT'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('fees.collect', 'fees.refund', 'fees.read')
WHERE r.code = 'FEE_OFFICER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
