# MoneyMate – API Documentation (v1.1 draft)

Base URL: `/api`. All endpoints except `/api/auth/**` and `GET /api/currencies` need `Authorization: Bearer <accessToken>`.
The user is always taken from the token; no endpoint accepts a `userId`.
Money values are sent as strings (e.g. `"4250.00"`) to avoid JavaScript floating-point errors.

Exact DTOs are finalized in each module's phase. This file lists the contract shape.

---

## MVP

### Auth – `/api/auth`

| Method | Endpoint           | Body                          | Result |
| ------ | ------------------ | ----------------------------- | ------ |
| POST   | `/register`        | `fullName, email, password`   | 201, OTP sent |
| POST   | `/verify-otp`      | `email, otp`                  | 200, email verified |
| POST   | `/resend-otp`      | `email`                       | 200 (429 within cooldown) |
| POST   | `/login`           | `email, password`             | 200 `{accessToken, expiresIn, user}` + refresh cookie · 401 `INVALID_CREDENTIALS` · 403 `EMAIL_NOT_VERIFIED` · 429 `ACCOUNT_LOCKED` |
| POST   | `/refresh`         | – (refresh cookie)            | 200 `{accessToken, expiresIn, user}` + rotated cookie · 401 `INVALID_SESSION` |
| POST   | `/logout`          | – (refresh cookie)            | 204, cookie cleared |
| POST   | `/forgot-password` | `email`                       | 200 (same response whether email exists or not); OTP sent |
| POST   | `/reset-password`  | `email, otp, newPassword`     | 200; unlocks account, revokes all sessions |

The refresh cookie is `refresh_token`: HttpOnly, `Path=/api/auth`, 7 days, rotated on every refresh. The access token (15 min, HS256 JWT, `sub` = user id) is sent as `Authorization: Bearer <token>` and kept in frontend memory only.

Locked response:
```json
{ "status": 429, "error": "ACCOUNT_LOCKED",
  "message": "Too many wrong attempts. Try again later.",
  "lockedUntil": "2026-12-08T17:35:30Z" }
```

### Users – `/api/users`

| Method | Endpoint                 | Purpose |
| ------ | ------------------------ | ------- |
| GET    | `/me`                    | Current profile |
| PUT    | `/me`                    | Update name, base currency, theme |
| PUT    | `/me/password`           | Change password (current + new) |
| GET    | `/me/sessions`           | Active sessions (device, IP, last used, `current: true/false`) |
| DELETE | `/me/sessions/{id}`      | Log out one session |
| DELETE | `/me/sessions/others`    | Log out all other sessions |

### Categories – `/api/categories`

| Method | Endpoint          | Purpose |
| ------ | ----------------- | ------- |
| GET    | `/?type=EXPENSE&includeArchived=false` | List (system categories excluded unless `includeSystem=true`) |
| POST   | `/`               | Create `{name, type, icon, color}` |
| PUT    | `/{id}`           | Rename / change icon, color |
| DELETE | `/{id}`           | Hard delete if unused, else archive |
| PATCH  | `/{id}/restore`   | Un-archive |

### Transactions – `/api/transactions`

| Method | Endpoint  | Purpose |
| ------ | --------- | ------- |
| GET    | `/`       | Filters: `type, categoryId, tagId, goalId, currency, from, to, search, page (0-based), size (max 100), sortField (transactionDate\|amount), sortDirection`. Returns `{items, page, size, totalItems, totalPages}` |
| GET    | `/{id}`   | One transaction |
| POST   | `/`       | Create `{type, categoryId, currencyCode, amount, transactionDate, description?, tagIds?}`. Savings categories are refused here; money moves in and out of a goal only through `/api/goals` |
| PUT    | `/{id}`   | Update |
| DELETE | `/{id}`   | Delete |

List item:
```json
{ "id": 1, "type": "EXPENSE", "amount": "50.0000", "currencyCode": "USD",
  "amountInBase": "4250.00", "baseCurrency": "INR",
  "category": {"id": 3, "name": "Food"}, "tags": [{"id": 2, "name": "goa-trip", "color": "#6366f1"}],
  "goalId": null, "source": "MANUAL", "attachmentCount": 0,
  "transactionDate": "2026-12-08", "description": "Lunch" }
```

### Budgets – `/api/budgets`

| Method | Endpoint                | Purpose |
| ------ | ----------------------- | ------- |
| GET    | `/?month=12&year=2026`  | Budgets with `spent, remaining, usagePercent` |
| POST   | `/`                     | `{categoryId (nullable), amount, month, year}` |
| PUT    | `/{id}`                 | Update amount |
| DELETE | `/{id}`                 | Delete |

### Recurring rules – `/api/recurring`

| Method | Endpoint             | Purpose |
| ------ | -------------------- | ------- |
| GET    | `/`                  | List rules with `nextRunDate` |
| GET    | `/upcoming?days=30`  | Upcoming due items (both modes) for dashboard |
| POST   | `/`                  | `{type, categoryId, currencyCode, amount?, description, mode, frequency, intervalCount, dayOfMonth?, startDate, endDate?, remindDaysBefore}` |
| PUT    | `/{id}`              | Update (recomputes `nextRunDate`) |
| PATCH  | `/{id}/pause`        | Pause |
| PATCH  | `/{id}/resume`       | Resume |
| DELETE | `/{id}`              | Delete rule (existing transactions kept) |
| POST   | `/{id}/pay`          | For REMIND_ONLY: create the transaction for the current due date `{amount, transactionDate?}` (date defaults to today) and move to the next due date. 409 `ALREADY_PAID` if that date already has one |

### Currencies – `/api/currencies`

| Method | Endpoint  | Purpose |
| ------ | --------- | ------- |
| GET    | `/`       | Active currencies (public) |
| GET    | `/rates`  | Latest fresh rate per currency (`rateToInr`) with `fetchedAt` (login required) |

### Dashboard – `/api/dashboard`

| Method | Endpoint                         | Purpose |
| ------ | -------------------------------- | ------- |
| GET    | `/summary?month=&year=`          | `{income, expense, saved, balance, savingsRate}` in base currency. Savings categories are excluded from income/expense; `saved` = Savings minus Savings Withdrawal; `balance = income - expense - saved`; `savingsRate = (income - expense) / income × 100` (null when no income). Month defaults to the current one |
| GET    | `/trends?months=6`               | Monthly income vs expense |
| GET    | `/category-breakdown?month=&year=` | Expense by category |
| GET    | `/recent?limit=5`                | Recent transactions |

### Reports – `/api/reports`

| Method | Endpoint                       | Purpose |
| ------ | ------------------------------ | ------- |
| GET    | `/monthly?month=&year=`        | Monthly report |
| GET    | `/yearly?year=`                | Month-by-month totals |
| GET    | `/categories?from=&to=&type=`  | Category-wise totals |
| GET    | `/tags?from=&to=`              | Expense per tag in base currency; a transaction with several tags counts under each |
| GET    | `/export?from=&to=`            | CSV download of transactions in their original currency (max 5 years). Text cells starting with `= + - @` get a leading `'` so Excel never runs them as formulas |

### Notifications – `/api/notifications`

| Method | Endpoint            | Purpose |
| ------ | ------------------- | ------- |
| GET    | `/?unreadOnly=true` | List |
| GET    | `/unread-count`     | Badge count |
| PATCH  | `/{id}/read`        | Mark read |
| PATCH  | `/read-all`         | Mark all read |

---

## Phase 2

### Tags – `/api/tags`
| Method | Endpoint  | Purpose |
| ------ | --------- | ------- |
| GET    | `/`       | List with usage count |
| POST   | `/`       | `{name, color}` |
| PUT    | `/{id}`   | Rename / color |
| DELETE | `/{id}`   | Delete (removes from transactions) |

### Savings goals – `/api/goals`
| Method | Endpoint             | Purpose |
| ------ | -------------------- | ------- |
| GET    | `/`                  | Goals with `savedAmount, progressPercent, monthlyNeeded` |
| GET    | `/{id}`              | Goal + its transactions |
| POST   | `/`                  | `{name, targetAmount, targetDate?, icon, color}` |
| PUT    | `/{id}`              | Update |
| POST   | `/{id}/deposit`      | `{amount, transactionDate, description?}` → creates Savings expense |
| POST   | `/{id}/withdraw`     | `{amount, transactionDate, description?}` → creates Savings Withdrawal income |
| PATCH  | `/{id}/archive`      | Archive |
| PATCH  | `/{id}/restore`      | Back to ACTIVE (or COMPLETED when the target is reached) |
| DELETE | `/{id}`              | Delete only if no transactions |

### Banks and statement import
| Method | Endpoint                              | Purpose |
| ------ | ------------------------------------- | ------- |
| GET    | `/api/banks/supported`                | Supported bank codes and names |
| GET    | `/api/users/me/banks`                 | My banks |
| POST   | `/api/users/me/banks`                 | `{bankCode, nickname?}` |
| DELETE | `/api/users/me/banks/{id}`            | Remove |
| POST   | `/api/imports` (multipart)            | `file, userBankId` → parses and returns preview `{importId, rows[], duplicates}` |
| POST   | `/api/imports/generic/columns` (multipart) | Generic mode: returns detected headers for mapping |
| POST   | `/api/imports/generic` (multipart)    | `file, mapping {dateColumn, descriptionColumn, debitColumn, creditColumn \| amountColumn, dateFormat}` → preview |
| GET    | `/api/imports/{id}`                   | Preview rows |
| PATCH  | `/api/imports/{id}/rows/{rowId}`      | Change category / select / deselect |
| POST   | `/api/imports/{id}/confirm`           | Save selected rows as transactions |
| POST   | `/api/imports/{id}/cancel`            | Cancel |
| GET    | `/api/imports`                        | Import history |

---

## Phase 3

### Receipts – `/api/transactions/{id}/attachments`
| Method | Endpoint             | Purpose |
| ------ | -------------------- | ------- |
| GET    | `/`                  | List attachments |
| POST   | `/` (multipart)      | Upload (JPEG/PNG/PDF, ≤ 5 MB, max 3) |
| GET    | `/{attachmentId}`    | Download (ownership checked) |
| DELETE | `/{attachmentId}`    | Delete |

---

## Status codes

| Code | When |
| ---- | ---- |
| 200/201/204 | Success |
| 400 | Validation failed, unreadable statement file |
| 401 | Missing/expired token, wrong credentials |
| 403 | Email not verified |
| 404 | Not found **or belongs to another user** (never reveal it exists) |
| 409 | Duplicate (email, category, tag, budget, goal name) |
| 413 | File too large |
| 415 | File type not allowed |
| 429 | Account locked, OTP resend cooldown |
| 503 | Exchange rate unavailable |
