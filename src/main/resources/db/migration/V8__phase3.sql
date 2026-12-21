ALTER TABLE employees ADD COLUMN vendor_id BIGINT;

ALTER TABLE schools ADD COLUMN location_sharing BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE schools ADD COLUMN location_retention_days INTEGER NOT NULL DEFAULT 30;
ALTER TABLE schools ADD COLUMN map_tile_url VARCHAR(500);

CREATE TABLE vendors (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(200) NOT NULL,
    phone VARCHAR(30),
    address VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT vendors_status_check CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT vendors_name_per_school UNIQUE (school_id, name)
);

ALTER TABLE employees
    ADD CONSTRAINT employees_vendor_fk FOREIGN KEY (vendor_id) REFERENCES vendors (id);

CREATE TABLE vendor_contracts (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    vendor_id BIGINT NOT NULL REFERENCES vendors (id),
    service_type VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    scope VARCHAR(500),
    hire_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    file_key VARCHAR(300),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT vendor_contracts_type_check CHECK (service_type IN ('TRANSPORT', 'SECURITY', 'HOUSEKEEPING')),
    CONSTRAINT vendor_contracts_status_check CHECK (status IN ('DRAFT', 'ACTIVE', 'ENDED')),
    CONSTRAINT vendor_contracts_dates_check CHECK (start_date <= end_date)
);

CREATE TABLE contract_invoices (
    id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL REFERENCES vendor_contracts (id),
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT contract_invoices_status_check CHECK (status IN ('DUE', 'PAID', 'CANCELLED')),
    CONSTRAINT contract_invoices_dates_check CHECK (period_start <= period_end)
);

CREATE TABLE contract_payments (
    id BIGSERIAL PRIMARY KEY,
    contract_invoice_id BIGINT NOT NULL REFERENCES contract_invoices (id),
    amount NUMERIC(12, 2) NOT NULL,
    paid_on DATE NOT NULL,
    method VARCHAR(40) NOT NULL,
    paid_by BIGINT REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE drivers (
    employee_id BIGINT PRIMARY KEY REFERENCES employees (id),
    license_number VARCHAR(80) NOT NULL,
    license_expiry DATE
);

CREATE TABLE transport_attendants (
    employee_id BIGINT PRIMARY KEY REFERENCES employees (id)
);

CREATE TABLE vehicles (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    registration_no VARCHAR(40) NOT NULL,
    model VARCHAR(100),
    vehicle_type VARCHAR(50),
    capacity INTEGER NOT NULL DEFAULT 0,
    ownership VARCHAR(20) NOT NULL,
    contract_id BIGINT REFERENCES vendor_contracts (id),
    driver_employee_id BIGINT REFERENCES employees (id),
    attendant_employee_id BIGINT REFERENCES employees (id),
    insurance_until DATE,
    registration_until DATE,
    fitness_until DATE,
    pollution_until DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT vehicles_ownership_check CHECK (ownership IN ('SCHOOL', 'VENDOR')),
    CONSTRAINT vehicles_registration_per_school UNIQUE (school_id, registration_no),
    CONSTRAINT vehicles_vendor_contract_check CHECK (
        (ownership = 'SCHOOL' AND contract_id IS NULL)
        OR (ownership = 'VENDOR' AND contract_id IS NOT NULL)
    )
);

CREATE TABLE routes (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(150) NOT NULL,
    vehicle_id BIGINT REFERENCES vehicles (id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT routes_name_per_school UNIQUE (school_id, name)
);

CREATE TABLE route_stops (
    id BIGSERIAL PRIMARY KEY,
    route_id BIGINT NOT NULL REFERENCES routes (id),
    name VARCHAR(150) NOT NULL,
    address VARCHAR(300),
    sequence INTEGER NOT NULL,
    pickup_time TIME,
    drop_time TIME,
    CONSTRAINT route_stops_sequence UNIQUE (route_id, sequence)
);

CREATE TABLE student_transport (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    academic_year_id BIGINT NOT NULL REFERENCES academic_years (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    route_id BIGINT NOT NULL REFERENCES routes (id),
    pickup_stop_id BIGINT NOT NULL REFERENCES route_stops (id),
    drop_stop_id BIGINT NOT NULL REFERENCES route_stops (id),
    start_date DATE NOT NULL,
    end_date DATE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT student_transport_status_check CHECK (status IN ('ACTIVE', 'ENDED'))
);

CREATE UNIQUE INDEX student_transport_one_active
    ON student_transport (student_id)
    WHERE status = 'ACTIVE';

CREATE TABLE trips (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    route_id BIGINT NOT NULL REFERENCES routes (id),
    vehicle_id BIGINT NOT NULL REFERENCES vehicles (id),
    driver_employee_id BIGINT NOT NULL REFERENCES employees (id),
    attendant_employee_id BIGINT REFERENCES employees (id),
    trip_type VARCHAR(20) NOT NULL,
    scheduled_start TIMESTAMPTZ,
    scheduled_end TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL,
    problem_note VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT trips_type_check CHECK (trip_type IN ('PICKUP', 'DROP')),
    CONSTRAINT trips_status_check CHECK (status IN ('SCHEDULED', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE UNIQUE INDEX trips_one_active_vehicle
    ON trips (vehicle_id)
    WHERE status = 'ACTIVE';

CREATE TABLE trip_events (
    id BIGSERIAL PRIMARY KEY,
    trip_id BIGINT NOT NULL REFERENCES trips (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    stop_id BIGINT REFERENCES route_stops (id),
    event_type VARCHAR(20) NOT NULL,
    at TIMESTAMPTZ NOT NULL,
    recorded_by BIGINT NOT NULL REFERENCES employees (id),
    note VARCHAR(500),
    CONSTRAINT trip_events_type_check CHECK (event_type IN ('BOARDED', 'DROPPED', 'MISSING'))
);

CREATE UNIQUE INDEX trip_events_once
    ON trip_events (trip_id, student_id, event_type);

CREATE TABLE trip_locations (
    id BIGSERIAL PRIMARY KEY,
    trip_id BIGINT NOT NULL REFERENCES trips (id),
    lat DOUBLE PRECISION NOT NULL,
    lng DOUBLE PRECISION NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX trip_locations_trip_recorded ON trip_locations (trip_id, recorded_at DESC);

CREATE TABLE vehicle_jobs (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT NOT NULL REFERENCES vehicles (id),
    job_type VARCHAR(40) NOT NULL,
    notes VARCHAR(500),
    amount NUMERIC(12, 2),
    done_on DATE,
    next_service_on DATE,
    file_key VARCHAR(300),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT vehicle_jobs_type_check CHECK (job_type IN ('SERVICE', 'REPAIR', 'FITNESS', 'INSURANCE', 'OTHER'))
);

CREATE TABLE visitors (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(200) NOT NULL,
    phone VARCHAR(30),
    address VARCHAR(300),
    purpose VARCHAR(300) NOT NULL,
    host_name VARCHAR(200),
    host_employee_id BIGINT REFERENCES employees (id),
    id_detail VARCHAR(100),
    pass_no VARCHAR(50),
    photo_file_key VARCHAR(300),
    in_at TIMESTAMPTZ NOT NULL,
    out_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT visitors_status_check CHECK (status IN ('IN', 'OUT'))
);

CREATE TABLE pickup_authorizations (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    visitor_name VARCHAR(200) NOT NULL,
    visitor_phone VARCHAR(30),
    valid_on DATE NOT NULL,
    created_by BIGINT NOT NULL REFERENCES employees (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE gate_pickups (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    parent_id BIGINT REFERENCES parents (id),
    authorization_id BIGINT REFERENCES pickup_authorizations (id),
    collector_name VARCHAR(200) NOT NULL,
    verified_by BIGINT NOT NULL REFERENCES employees (id),
    at TIMESTAMPTZ NOT NULL,
    CONSTRAINT gate_pickups_who_check CHECK (
        parent_id IS NOT NULL OR authorization_id IS NOT NULL
    )
);

CREATE TABLE reception_calls (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    caller_name VARCHAR(200) NOT NULL,
    phone VARCHAR(30),
    purpose VARCHAR(300) NOT NULL,
    follow_up_on DATE,
    assigned_employee_id BIGINT REFERENCES employees (id),
    status VARCHAR(20) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT reception_calls_status_check CHECK (status IN ('OPEN', 'DONE'))
);

CREATE TABLE health_incidents (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    incident_at TIMESTAMPTZ NOT NULL,
    description VARCHAR(1000) NOT NULL,
    action_taken VARCHAR(1000),
    follow_up VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    recorded_by BIGINT NOT NULL REFERENCES employees (id),
    parents_notified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT health_incidents_status_check CHECK (status IN ('OPEN', 'RESOLVED'))
);

CREATE TABLE safety_alerts (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    student_id BIGINT NOT NULL REFERENCES students (id),
    trip_id BIGINT REFERENCES trips (id),
    health_incident_id BIGINT REFERENCES health_incidents (id),
    kind VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    body VARCHAR(1000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT safety_alerts_kind_check CHECK (kind IN ('MISSING_CHILD', 'HEALTH')),
    CONSTRAINT safety_alerts_status_check CHECK (status IN ('OPEN', 'CLOSED'))
);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('transport.manage', 'contracts.manage', 'trips.operate', 'trips.board')
WHERE r.code = 'TRANSPORT_MANAGER'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('trips.operate', 'trips.board')
WHERE r.code = 'BUS_DRIVER'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'trips.board'
WHERE r.code = 'BUS_ATTENDANT'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'vehicles.maintain'
WHERE r.code = 'VEHICLE_MAINTENANCE'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('visitors.write', 'pickup.verify')
WHERE r.code = 'SECURITY_GUARD'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('visitors.write', 'admissions.read', 'admissions.write', 'students.read')
WHERE r.code = 'RECEPTIONIST'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('medical.read', 'medical.write', 'students.read')
WHERE r.code = 'NURSE'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'medical.read'
WHERE r.code = 'PRINCIPAL'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('contracts.invoice', 'contracts.pay', 'contracts.manage')
WHERE r.code = 'ACCOUNTANT'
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
JOIN permissions p ON p.code IN ('trips.operate', 'trips.board')
WHERE r.code = 'TRANSPORT_MANAGER'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
