CREATE TABLE employees (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    user_id BIGINT REFERENCES users (id),
    name VARCHAR(200) NOT NULL,
    employee_code VARCHAR(50) NOT NULL,
    phone VARCHAR(30),
    status VARCHAR(20) NOT NULL,
    reports_to_employee_id BIGINT REFERENCES employees (id),
    engagement VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT employees_status_check CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT employees_engagement_check CHECK (engagement IN ('PAYROLL', 'VENDOR')),
    CONSTRAINT employees_code_per_school UNIQUE (school_id, employee_code)
);

CREATE TABLE academic_years (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(50) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT academic_years_status_check CHECK (status IN ('PLANNED', 'ACTIVE', 'CLOSED')),
    CONSTRAINT academic_years_dates_check CHECK (start_date < end_date),
    CONSTRAINT academic_years_name_per_school UNIQUE (school_id, name)
);

CREATE UNIQUE INDEX academic_years_one_active
    ON academic_years (school_id)
    WHERE status = 'ACTIVE';

CREATE TABLE classes (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(100) NOT NULL,
    sequence INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT classes_name_per_school UNIQUE (school_id, name)
);

CREATE TABLE sections (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES classes (id),
    name VARCHAR(50) NOT NULL,
    class_teacher_employee_id BIGINT REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT sections_name_per_class UNIQUE (class_id, name)
);

CREATE TABLE subjects (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(150) NOT NULL,
    credits NUMERIC(4, 1),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT subjects_name_per_school UNIQUE (school_id, name)
);

CREATE TABLE offerings (
    id BIGSERIAL PRIMARY KEY,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years (id),
    subject_id BIGINT NOT NULL REFERENCES subjects (id),
    section_id BIGINT NOT NULL REFERENCES sections (id),
    teacher_employee_id BIGINT NOT NULL REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT offerings_once_per_section UNIQUE (academic_year_id, subject_id, section_id)
);

CREATE TABLE timetable_slots (
    id BIGSERIAL PRIMARY KEY,
    offering_id BIGINT NOT NULL REFERENCES offerings (id),
    weekday SMALLINT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT timetable_weekday_check CHECK (weekday BETWEEN 1 AND 7),
    CONSTRAINT timetable_time_check CHECK (start_time < end_time)
);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('employees.write', 'classes.write', 'timetable.write')
WHERE r.code = 'SCHOOL_ADMIN';
