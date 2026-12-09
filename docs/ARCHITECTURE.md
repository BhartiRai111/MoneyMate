# MoneyMate – Architecture (v1.1)

## 1. Style

**Modular monolith**: one Spring Boot application, one PostgreSQL database. Each business module (auth, user, category, transaction, budget, currency, dashboard, report, notification) lives in its own package and owns its own controller/service/repository/entity/dto. Modules talk to each other only through service classes, never through another module's repository.

```
React (Vite)  ──Axios──▶  Spring Boot REST API  ──JPA──▶  PostgreSQL
                               │
                               ├──▶ Email provider (OTP mails)
                               └──▶ Exchange-rate provider (live rates)
```

API keys for the email and exchange-rate providers stay in backend environment variables, never in frontend code.

## 2. Request flow (example: add an expense)

1. User fills the form (amount, currency, category, date) in React.
2. Axios sends `POST /api/transactions` with the access token in the `Authorization` header.
3. JWT filter validates the token and puts the user in the `SecurityContext`.
4. Controller validates the DTO (Jakarta Validation).
5. Service checks that the category belongs to this user and matches the transaction type.
6. Repository saves the row (original amount + currency only).
7. Response returns the saved transaction; dashboard refetches its summary.

The user id always comes from the security context, never from the request body or URL.

## 3. Backend package structure

```
backend/src/main/java/com/moneymate/
├── config/            # CORS, Jackson, scheduling, OpenAPI
├── security/          # JWT filter, JwtService, SecurityConfig
├── auth/              # register, verify-otp, login, refresh, logout, password reset
├── user/              # profile, base currency
├── category/
├── transaction/
├── budget/
├── recurring/         # recurring rules, scheduler, bill reminders
├── goal/              # savings goals (Phase 2)
├── tag/               # tags (Phase 2)
├── importer/          # user banks, statement parsers, import preview (Phase 2)
├── attachment/        # receipts, file storage (Phase 3)
├── currency/          # currencies, exchange rates, conversion service
├── dashboard/
├── report/
├── notification/
├── common/
│   ├── exception/     # GlobalExceptionHandler, custom exceptions
│   ├── response/      # ApiResponse / ErrorResponse
│   ├── constants/
│   └── util/
└── MoneyMateApplication.java
```

Each module folder contains `controller/`, `service/`, `repository/`, `entity/`, `dto/` where applicable.

## 4. Frontend structure

```
frontend/src/
├── assets/
├── components/   # common/, layout/, forms/, charts/, ui/ (shadcn)
├── features/     # auth/, dashboard/, transactions/, categories/, budgets/, recurring/, goals/, tags/, imports/, reports/, notifications/, settings/
├── services/     # apiClient.js + one service file per module
├── context/      # AuthContext (access token in memory)
├── hooks/
├── routes/       # AppRoutes, ProtectedRoute
├── utils/        # currency/date formatting
├── constants/
├── App.jsx
└── main.jsx
```

Components never call Axios directly; they go through `services/`.

## 5. Authentication

### Registration + OTP
1. Register → validate → BCrypt hash → save user with `email_verified = false`.
2. Generate 6-digit OTP → store its hash with expiry → send email.
3. User submits OTP → check hash, expiry and attempts → mark email verified.

OTP rules: 6 digits, 5-minute expiry, max 5 attempts per OTP, 60-second resend cooldown, resend invalidates the previous OTP, login blocked until verified.

### Tokens
| Token         | Lifetime | Where it lives                                |
| ------------- | -------- | --------------------------------------------- |
| Access (JWT)  | 15 min   | Frontend memory (React context)               |
| Refresh       | 7 days   | HttpOnly, Secure cookie; SHA-256 hash in DB   |

- Access tokens are signed/validated with Spring Security's Nimbus JWT support (`spring-boot-starter-oauth2-resource-server`), HS256, secret from `JWT_SECRET`.
- `POST /api/auth/refresh` rotates the refresh token (old one revoked, new one issued).
- Logout revokes the current refresh token and clears the cookie.
- On page reload the frontend calls `/refresh` to get a new access token.

**Deployment note:** if frontend and backend are on different domains, the cookie needs `SameSite=None; Secure`, and CORS needs `allowCredentials(true)` with the exact frontend origin. Same-site deployment (e.g. reverse proxy under one domain) can use `SameSite=Strict`.

## 6. Multi-currency (live-rate policy)

- Transactions store only the original `amount` + `currency_code`.
- `exchange_rates` keeps a history of fetched rates (`rate_to_inr`).
- A scheduled job refreshes rates periodically (e.g. every 6 hours); a rate older than the freshness window (e.g. 24 hours) triggers an on-demand fetch.
- If no fresh rate is available, the last known rate is used only within the freshness window; otherwise the API returns an error instead of inventing a rate.
- Conversion to the user's base currency uses a cross-rate through INR:

```
amount_in_base = amount × rate_to_inr(from_currency) ÷ rate_to_inr(base_currency)
```

- Rounding: convert with full precision, round only the final displayed value using the target currency's `decimal_places` (`RoundingMode.HALF_EVEN`).
- **Consequence (accepted):** historical reports in the base currency can change when rates change. The UI labels converted figures as "approx., at current rates".

## 7. Progressive login lockout

State lives on the `users` row: `failed_login_attempts`, `lockout_level`, `locked_until`, `last_failed_login_at`.

```
LEVELS = [ (attemptsAllowed=3, lock=30s),
           (attemptsAllowed=2, lock=30m),
           (attemptsAllowed=1, lock=1h),
           (attemptsAllowed=1, lock=1d) ]      # level 3+ reuses the last entry

login(email, password):
  user = find by email (if none → same "Invalid credentials" response, BCrypt still run to keep timing equal)
  if user.locked_until > now → 429 { lockedUntil }
  if last_failed_login_at < now - 24h → level = 0, attempts = 0      # decay
  if password matches → level = 0, attempts = 0, locked_until = null → issue tokens
  else:
     attempts += 1
     if attempts >= LEVELS[level].attemptsAllowed:
         locked_until = now + LEVELS[level].lock
         if lock >= 30m → send security alert email
         level = min(level + 1, 3); attempts = 0
         → 429 { lockedUntil }
     → 401 "Invalid credentials"
```

- The update runs in one DB transaction with a row lock (`SELECT ... FOR UPDATE`) so parallel requests cannot bypass the count.
- Password reset sets level = 0, attempts = 0, locked_until = null.
- Frontend reads `lockedUntil` from the 429 response and runs a countdown from server time.

## 8. Scheduled jobs

| Job                     | Schedule      | Work |
| ----------------------- | ------------- | ---- |
| Exchange rate refresh   | every 6 hours | Fetch rates, insert into `exchange_rates` |
| Recurring rules         | hourly at :30 IST | For each active rule with `next_run_date <= today`: AUTO_ADD → create transaction; advance `next_run_date` |
| Bill reminders          | daily 08:00 IST | REMIND_ONLY rules due within `remind_days_before` → notification (once per due date) |
| Cleanup                 | daily         | Delete expired OTPs, refresh tokens, cancelled import previews |

**Idempotency:** `transactions` has a unique index on `(recurring_rule_id, transaction_date)`. If the job runs twice or the server restarts mid-run, the second insert fails and is skipped, so the same salary is never added twice. If the server was down for several days, the job catches up all missed dates (it runs hourly, so a restart is caught up within the hour). Dates before a rule is created, edited or resumed are never back-filled.

## 9. Bank statement import

```
upload file + userBankId
   → StatementParserFactory picks parser by bank code (SBI / HDFC / ICICI / GENERIC)
   → parser.parse(file) → List<ParsedRow>
   → duplicate check (import_hash) + category suggestion (previous transactions with same description)
   → save rows in statement_import_rows (status = PREVIEW)
user edits / deselects rows → confirm
   → selected rows inserted as transactions in one DB transaction (status = COMPLETED)
```

- `StatementParser` interface, one implementation per bank (Strategy pattern). A new bank = a new class + a new `bank_code`.
- `import_hash = SHA-256(user_id | date | amount | normalized description)` stored on transactions; matching rows are flagged as duplicates.
- Libraries: Apache Commons CSV for `.csv`, Apache POI for `.xlsx`.
- Limits: 2 MB file, 5,000 rows.

## 10. File storage (receipts)

- `FileStorageService` interface with `LocalFileStorageService` (dev) and a cloud implementation (deploy), selected by a Spring profile.
- Files saved under a random UUID name, outside any public folder; original name kept only in the DB.
- Content type checked from file bytes (Apache Tika), not just the extension.
- Download only via `GET /api/transactions/{id}/attachments/{attachmentId}` after checking ownership.

## 11. Error handling

All errors return one shape:

```json
{
  "timestamp": "2026-12-08T12:00:00Z",
  "status": 400,
  "error": "VALIDATION_FAILED",
  "message": "Amount must be greater than 0",
  "path": "/api/transactions",
  "fieldErrors": { "amount": "must be greater than 0" }
}
```
