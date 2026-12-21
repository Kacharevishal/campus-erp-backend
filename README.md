# Campus ERP backend

Spring Boot API for Campus ERP. Phases 1–3 are complete. Phase 4 Module A (payroll / salary slips) is included; restart the API so Flyway can apply through `V9__phase4`.

Sign-in is `POST /api/v1/auth/login` with an email or a phone, plus a password. The access token carries the user id only. Each request reloads that user's roles. The school id is read from the user row, so a school user who asks for another school gets 404.

## Run

Start PostgreSQL from the repository root:

```
docker compose up -d
```

Then, in this folder:

```
./mvnw.cmd spring-boot:run
```

The API listens on port 8081. Swagger is at http://localhost:8081/swagger-ui.html.

The first start creates a Super Admin when the users table is empty:

- Email: `admin@campus.local`
- Password: `ChangeMeLocal1`

Set `CAMPUS_ADMIN_PASSWORD` and `CAMPUS_JWT_SECRET` before using this outside your machine. The database password default is `campus` on port 5432, which is the local PostgreSQL install. Docker Compose still publishes PostgreSQL on port 5433.
