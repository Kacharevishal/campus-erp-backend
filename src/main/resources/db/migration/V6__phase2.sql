ALTER TABLE schools ADD COLUMN loan_days INTEGER NOT NULL DEFAULT 14;
ALTER TABLE schools ADD COLUMN fine_per_day NUMERIC(12, 2) NOT NULL DEFAULT 1;

ALTER TABLE employees ADD COLUMN department_id BIGINT;
ALTER TABLE employees ADD COLUMN joining_date DATE;
ALTER TABLE employees ADD COLUMN designation VARCHAR(100);

CREATE TABLE departments (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(150) NOT NULL,
    hod_employee_id BIGINT REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT departments_name_per_school UNIQUE (school_id, name)
);

ALTER TABLE employees
    ADD CONSTRAINT employees_department_fk FOREIGN KEY (department_id) REFERENCES departments (id);

ALTER TABLE subjects ADD COLUMN department_id BIGINT REFERENCES departments (id);

CREATE TABLE lesson_plans (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees (id),
    title VARCHAR(200) NOT NULL,
    body TEXT,
    file_key VARCHAR(300),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT lesson_plans_status_check CHECK (status IN ('DRAFT', 'SUBMITTED', 'REVIEWED'))
);

CREATE TABLE exam_schedules (
    id BIGSERIAL PRIMARY KEY,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years (id),
    name VARCHAR(150) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    marks_open_at TIMESTAMPTZ,
    marks_close_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT exam_schedules_dates_check CHECK (start_date <= end_date)
);

ALTER TABLE assessments ADD COLUMN exam_schedule_id BIGINT REFERENCES exam_schedules (id);

CREATE TABLE programs (
    id BIGSERIAL PRIMARY KEY,
    department_id BIGINT NOT NULL REFERENCES departments (id),
    name VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT programs_name_per_department UNIQUE (department_id, name)
);

CREATE TABLE semesters (
    id BIGSERIAL PRIMARY KEY,
    program_id BIGINT NOT NULL REFERENCES programs (id),
    academic_year_id BIGINT NOT NULL REFERENCES academic_years (id),
    number INTEGER NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT semesters_once UNIQUE (program_id, academic_year_id, number),
    CONSTRAINT semesters_dates_check CHECK (start_date < end_date)
);

ALTER TABLE offerings ADD COLUMN semester_id BIGINT REFERENCES semesters (id);
ALTER TABLE enrollments ADD COLUMN semester_id BIGINT REFERENCES semesters (id);

CREATE TABLE course_enrollments (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students (id),
    offering_id BIGINT NOT NULL REFERENCES offerings (id),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT course_enrollments_once UNIQUE (student_id, offering_id),
    CONSTRAINT course_enrollments_status_check CHECK (status IN ('ACTIVE', 'LEFT'))
);

CREATE TABLE sports_events (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(150) NOT NULL,
    event_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE sports_results (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES sports_events (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    result VARCHAR(100) NOT NULL,
    CONSTRAINT sports_results_once UNIQUE (event_id, student_id)
);

CREATE TABLE books (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    title VARCHAR(300) NOT NULL,
    author VARCHAR(200),
    isbn VARCHAR(40),
    publisher VARCHAR(200),
    category VARCHAR(100),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE book_copies (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    book_id BIGINT NOT NULL REFERENCES books (id),
    copy_code VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT book_copies_code_per_school UNIQUE (school_id, copy_code),
    CONSTRAINT book_copies_status_check CHECK (status IN ('AVAILABLE', 'ISSUED'))
);

CREATE TABLE book_loans (
    id BIGSERIAL PRIMARY KEY,
    copy_id BIGINT NOT NULL REFERENCES book_copies (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    issued_on DATE NOT NULL,
    due_on DATE NOT NULL,
    returned_on DATE,
    fine_amount NUMERIC(12, 2) NOT NULL DEFAULT 0
);

CREATE TABLE leave_requests (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    student_id BIGINT REFERENCES students (id),
    employee_id BIGINT REFERENCES employees (id),
    leave_type VARCHAR(50) NOT NULL,
    from_date DATE NOT NULL,
    to_date DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL,
    recommended_by BIGINT REFERENCES employees (id),
    decided_by BIGINT REFERENCES employees (id),
    decision_note VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT leave_requests_one_subject CHECK (
        (student_id IS NOT NULL AND employee_id IS NULL)
        OR (student_id IS NULL AND employee_id IS NOT NULL)
    ),
    CONSTRAINT leave_requests_dates_check CHECK (from_date <= to_date),
    CONSTRAINT leave_requests_status_check CHECK (status IN ('SUBMITTED', 'RECOMMENDED', 'APPROVED', 'REJECTED'))
);

CREATE TABLE leave_balances (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees (id),
    leave_type VARCHAR(50) NOT NULL,
    days_remaining NUMERIC(6, 1) NOT NULL,
    CONSTRAINT leave_balances_once UNIQUE (employee_id, leave_type)
);

CREATE TABLE employee_documents (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees (id),
    doc_type VARCHAR(50) NOT NULL,
    file_key VARCHAR(300) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE staff_attendance (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees (id),
    session_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT staff_attendance_once UNIQUE (employee_id, session_date),
    CONSTRAINT staff_attendance_status_check CHECK (status IN ('present', 'absent', 'late', 'leave'))
);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('attendance.read', 'results.read', 'messages.send', 'leave.approve')
WHERE r.code = 'CLASS_TEACHER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('results.read', 'leave.approve')
WHERE r.code = 'HOD'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('exams.schedule', 'marks.publish', 'results.read')
WHERE r.code = 'EXAM_COORDINATOR'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('attendance.mark', 'attendance.read')
WHERE r.code = 'SPORTS_TEACHER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'library.manage'
WHERE r.code = 'LIBRARIAN'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'hr.manage'
WHERE r.code = 'HR_MANAGER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'leave.apply'
WHERE r.code = 'STAFF'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'leave.apply'
WHERE r.code IN ('STUDENT', 'PARENT')
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'leave.approve'
WHERE r.code IN ('PRINCIPAL', 'VICE_PRINCIPAL')
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
