# Backend setup notes

Requirements: JDK 21, Maven 3.9+, Docker (for PostgreSQL).

```bash
# from the project root
cp .env.example .env            # then edit: POSTGRES_PASSWORD and JWT_SECRET (see below)
docker compose up -d            # starts PostgreSQL
cd backend
mvn spring-boot:run             # or run MoneyMateApplication from IntelliJ with working dir = backend/
```

Check: http://localhost:8080/actuator/health -> `{"status":"UP"}`

## Required .env values
- `POSTGRES_PASSWORD` – any password (also used by Docker Compose).
- `JWT_SECRET` – at least 32 characters, e.g. `openssl rand -base64 48`. The backend refuses to start without it.

## Email / OTP in development
With `MAIL_ENABLED=false` (default) no email is sent. The 6-digit code is printed in the backend console:

```
[DEV EMAIL] To: you@example.com | REGISTRATION code: 482913 (valid 5 min)
```

Set `MAIL_ENABLED=true` plus the `MAIL_*` SMTP values to send real emails.

## Notes
- Spring Boot 4.2 (Java 21). If Maven cannot find `4.2.0`, change the parent version to the latest 4.2.x.
- The app reads `../.env`, so start it from `backend/` (IntelliJ: set the run configuration's working directory to `backend`).
- Schema is owned by Flyway (`ddl-auto: validate`). Migrations: `src/main/resources/db/migration`.
- Tests: `mvn test` (currently `LockoutPolicyTest`, pure unit test, no database needed).
- Auth endpoints are listed in `API_DOCUMENTATION.md`. Lockout rules: `PRD.md` section 3.A.
- Refresh cookie: `Secure` is off for local HTTP. Set `COOKIE_SECURE=true` in production.

## Quick API check with curl
```bash
curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"fullName":"Test User","email":"test@example.com","password":"Secret123"}'
# read the code from the console, then:
curl -X POST localhost:8080/api/auth/verify-otp -H 'Content-Type: application/json' \
  -d '{"email":"test@example.com","otp":"123456"}'
curl -i -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"test@example.com","password":"Secret123"}'
```
