CREATE TABLE schools (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    code VARCHAR(50) NOT NULL,
    level VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    time_zone VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT schools_code_unique UNIQUE (code),
    CONSTRAINT schools_level_check CHECK (level IN ('SCHOOL', 'COLLEGE', 'BOTH')),
    CONSTRAINT schools_status_check CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT REFERENCES schools (id),
    email VARCHAR(255),
    phone VARCHAR(30),
    password_hash VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT users_status_check CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT users_login_check CHECK (email IS NOT NULL OR phone IS NOT NULL)
);

CREATE UNIQUE INDEX users_email_per_school
    ON users (school_id, lower(email))
    WHERE email IS NOT NULL AND school_id IS NOT NULL;

CREATE UNIQUE INDEX users_email_platform
    ON users (lower(email))
    WHERE email IS NOT NULL AND school_id IS NULL;

CREATE UNIQUE INDEX users_phone_per_school
    ON users (school_id, phone)
    WHERE phone IS NOT NULL AND school_id IS NOT NULL;

CREATE UNIQUE INDEX users_phone_platform
    ON users (phone)
    WHERE phone IS NOT NULL AND school_id IS NULL;

CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    dashboard VARCHAR(50) NOT NULL
);

CREATE TABLE permissions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL REFERENCES roles (id),
    permission_id BIGINT NOT NULL REFERENCES permissions (id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE user_roles (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id),
    role_id BIGINT NOT NULL REFERENCES roles (id),
    school_id BIGINT REFERENCES schools (id)
);

CREATE UNIQUE INDEX user_roles_platform
    ON user_roles (user_id, role_id)
    WHERE school_id IS NULL;

CREATE UNIQUE INDEX user_roles_school
    ON user_roles (user_id, role_id, school_id)
    WHERE school_id IS NOT NULL;

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT REFERENCES schools (id),
    actor_user_id BIGINT REFERENCES users (id),
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
