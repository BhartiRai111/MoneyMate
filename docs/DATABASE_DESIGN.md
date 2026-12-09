# MoneyMate – Database Design (v1.1)

Database: `moneymate` (PostgreSQL 17). Schema is created and changed **only through Flyway migrations** in `backend/src/main/resources/db/migration/`.

Conventions:
- Primary keys: `BIGINT GENERATED ALWAYS AS IDENTITY` (except `currencies`, keyed by ISO code).
- Money: `NUMERIC(19,4)`, Java `BigDecimal`. Rates: `NUMERIC(20,8)`.
- Timestamps: `TIMESTAMPTZ`, stored in UTC.
- Enums stored as `VARCHAR` with a `CHECK` constraint (`@Enumerated(EnumType.STRING)` in JPA).
- Every user-owned table has `user_id` with `ON DELETE CASCADE`.

Tables are grouped by the phase that introduces them.

---

## MVP tables

### 1. `users`
| Column                | Type         | Rule                         |
| --------------------- | ------------ | ---------------------------- |
| id                    | BIGINT       | PK                           |
| full_name             | VARCHAR(100) | NOT NULL                     |
| email                 | VARCHAR(255) | NOT NULL, unique on `LOWER(email)` |
| password_hash         | VARCHAR(255) | NOT NULL                     |
| email_verified        | BOOLEAN      | NOT NULL, default FALSE      |
| base_currency         | VARCHAR(3)   | NOT NULL, default 'INR', FK → currencies |
| theme                 | VARCHAR(10)  | 'LIGHT' / 'DARK' / 'SYSTEM', default 'SYSTEM' |
| failed_login_attempts | SMALLINT     | NOT NULL, default 0          |
| lockout_level         | SMALLINT     | NOT NULL, default 0, 0–3     |
| locked_until          | TIMESTAMPTZ  | NULL                         |
| last_failed_login_at  | TIMESTAMPTZ  | NULL                         |
| is_active             | BOOLEAN      | NOT NULL, default TRUE       |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL                    |

### 2. `email_verifications`
| Column              | Type         | Rule                 |
| ------------------- | ------------ | -------------------- |
| id                  | BIGINT       | PK                   |
| user_id             | BIGINT       | FK → users           |
| purpose             | VARCHAR(20)  | 'REGISTRATION' / 'PASSWORD_RESET' |
| otp_hash            | VARCHAR(255) | NOT NULL             |
| expires_at          | TIMESTAMPTZ  | NOT NULL             |
| attempts            | SMALLINT     | NOT NULL, default 0, 0–5 |
| resend_available_at | TIMESTAMPTZ  | NOT NULL             |
| used_at             | TIMESTAMPTZ  | NULL                 |
| invalidated_at      | TIMESTAMPTZ  | NULL (set on resend) |
| created_at          | TIMESTAMPTZ  | NOT NULL             |

Password reset also uses email OTP, so the separate `password_reset_tokens` table from v1.0 is removed.

### 3. `refresh_tokens` (sessions)
| Column       | Type         | Rule                          |
| ------------ | ------------ | ----------------------------- |
| id           | BIGINT       | PK                            |
| user_id      | BIGINT       | FK → users                    |
| token_hash   | VARCHAR(255) | NOT NULL, UNIQUE (SHA-256)    |
| user_agent   | VARCHAR(300) | NULL                          |
| ip_address   | VARCHAR(45)  | NULL (IPv6-safe length)       |
| last_used_at | TIMESTAMPTZ  | NOT NULL                      |
| expires_at   | TIMESTAMPTZ  | NOT NULL                      |
| revoked_at   | TIMESTAMPTZ  | NULL                          |
| created_at   | TIMESTAMPTZ  | NOT NULL                      |

Active sessions = rows with `revoked_at IS NULL AND expires_at > now()`.

### 4. `currencies`
| Column         | Type        | Example      |
| -------------- | ----------- | ------------ |
| code           | VARCHAR(3)  | PK, 'INR'    |
| name           | VARCHAR(80) | Indian Rupee |
| symbol         | VARCHAR(8)  | ₹            |
| decimal_places | SMALLINT    | 2 (JPY = 0)  |
| is_active      | BOOLEAN     | TRUE         |

Seeded: INR, USD, EUR, GBP, AED, CAD, AUD, JPY.

### 5. `exchange_rates`
| Column        | Type          | Rule               |
| ------------- | ------------- | ------------------ |
| id            | BIGINT        | PK                 |
| currency_code | VARCHAR(3)    | FK → currencies    |
| rate_to_inr   | NUMERIC(20,8) | > 0                |
| provider      | VARCHAR(100)  | NOT NULL           |
| fetched_at    | TIMESTAMPTZ   | NOT NULL           |

Index `(currency_code, fetched_at DESC)`. Cross-rate formula in ARCHITECTURE.md §6.

### 6. `categories`
| Column      | Type        | Rule                         |
| ----------- | ----------- | ---------------------------- |
| id          | BIGINT      | PK                           |
| user_id     | BIGINT      | FK → users                   |
| name        | VARCHAR(80) | NOT NULL                     |
| type        | VARCHAR(20) | 'INCOME' / 'EXPENSE'         |
| icon        | VARCHAR(50) | NULL                         |
| color       | VARCHAR(20) | NULL                         |
| is_default  | BOOLEAN     | NOT NULL, default FALSE      |
| is_system   | BOOLEAN     | NOT NULL, default FALSE (Savings / Savings Withdrawal) |
| is_archived | BOOLEAN     | NOT NULL, default FALSE      |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL         |

- Unique index `(user_id, type, LOWER(name))`.
- `UNIQUE (id, user_id, type)` – target for composite FKs.
- System categories are created at registration with the defaults; they cannot be renamed, archived or chosen manually (only through goals).

### 7. `transactions`
| Column            | Type          | Rule                      | Phase |
| ----------------- | ------------- | ------------------------- | ----- |
| id                | BIGINT        | PK                        | MVP |
| user_id           | BIGINT        | FK → users                | MVP |
| category_id       | BIGINT        | NOT NULL                  | MVP |
| currency_code     | VARCHAR(3)    | FK → currencies           | MVP |
| amount            | NUMERIC(19,4) | > 0                       | MVP |
| type              | VARCHAR(20)   | 'INCOME' / 'EXPENSE'      | MVP |
| description       | VARCHAR(500)  | NULL                      | MVP |
| transaction_date  | DATE          | NOT NULL                  | MVP |
| source            | VARCHAR(20)   | 'MANUAL' / 'RECURRING' / 'IMPORT', default 'MANUAL' | MVP |
| recurring_rule_id | BIGINT        | NULL, FK → recurring_rules ON DELETE SET NULL | MVP |
| goal_id           | BIGINT        | NULL, FK → savings_goals  | Phase 2 |
| import_id         | BIGINT        | NULL, FK → statement_imports ON DELETE SET NULL | Phase 2 |
| import_hash       | VARCHAR(64)   | NULL                      | Phase 2 |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL            | MVP |

Constraints:
- Composite FK `(category_id, user_id, type) → categories(id, user_id, type)`, ON DELETE RESTRICT → category belongs to the same user **and** has the same type.
- Unique index `(recurring_rule_id, transaction_date)` WHERE `recurring_rule_id IS NOT NULL` → a recurring rule can never create two transactions for the same date.
- Goal rules (service layer): `goal_id` set ⇔ category `is_system = TRUE`; goal transactions must be in the base currency.

Indexes: `(user_id, transaction_date DESC)`, `(user_id, category_id)`, `(user_id, import_hash)`.

### 8. `budgets`
| Column        | Type          | Rule                       |
| ------------- | ------------- | -------------------------- |
| id            | BIGINT        | PK                         |
| user_id       | BIGINT        | FK → users                 |
| category_id   | BIGINT        | NULL = overall monthly budget |
| category_type | VARCHAR(20)   | 'EXPENSE' when category set, else NULL |
| amount        | NUMERIC(19,4) | > 0 (base currency)        |
| month         | SMALLINT      | 1–12                       |
| year          | SMALLINT      | 2000–2100                  |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL           |

- Composite FK `(category_id, user_id, category_type) → categories(id, user_id, type)` + check `category_type = 'EXPENSE'`.
- `UNIQUE NULLS NOT DISTINCT (user_id, category_id, month, year)` – only one overall budget per month.
- Spent amount excludes system (Savings) categories.

### 9. `recurring_rules`
| Column             | Type          | Rule |
| ------------------ | ------------- | ---- |
| id                 | BIGINT        | PK |
| user_id            | BIGINT        | FK → users |
| category_id        | BIGINT        | NOT NULL |
| type               | VARCHAR(20)   | 'INCOME' / 'EXPENSE' |
| currency_code      | VARCHAR(3)    | FK → currencies |
| amount             | NUMERIC(19,4) | NULL allowed only for REMIND_ONLY; > 0 when set |
| description        | VARCHAR(500)  | NULL |
| mode               | VARCHAR(20)   | 'AUTO_ADD' / 'REMIND_ONLY' |
| frequency          | VARCHAR(10)   | 'DAILY' / 'WEEKLY' / 'MONTHLY' / 'YEARLY' |
| interval_count     | SMALLINT      | NOT NULL, default 1, 1–12 |
| day_of_month       | SMALLINT      | NULL, 1–31 (MONTHLY/YEARLY; 31 → last day of short months) |
| start_date         | DATE          | NOT NULL |
| end_date           | DATE          | NULL, ≥ start_date |
| next_run_date      | DATE          | NOT NULL |
| remind_days_before | SMALLINT      | NOT NULL, default 3, 0–30 |
| last_reminded_for  | DATE          | NULL (due date last reminded – prevents duplicate reminders) |
| is_active          | BOOLEAN       | NOT NULL, default TRUE |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL |

- Composite FK `(category_id, user_id, type) → categories(id, user_id, type)`.
- Check: `mode = 'REMIND_ONLY' OR amount IS NOT NULL`.
- Index `(is_active, next_run_date)` for the daily job.

### 10. `notifications`
| Column     | Type         | Rule                    |
| ---------- | ------------ | ----------------------- |
| id         | BIGINT       | PK                      |
| user_id    | BIGINT       | FK → users              |
| title      | VARCHAR(150) | NOT NULL                |
| message    | VARCHAR(500) | NOT NULL                |
| type       | VARCHAR(30)  | 'BUDGET_WARNING', 'BUDGET_EXCEEDED', 'BILL_REMINDER', 'RECURRING_ADDED', 'GOAL_COMPLETED', 'SECURITY_ALERT' |
| ref_id     | BIGINT       | NULL (budget / rule / goal id for "open" links) |
| is_read    | BOOLEAN      | NOT NULL, default FALSE |
| created_at | TIMESTAMPTZ  | NOT NULL                |

Index `(user_id, is_read, created_at DESC)`.

---

## Phase 2 tables

### 11. `tags` and `transaction_tags`
`tags`: id, user_id (FK), name VARCHAR(40), color VARCHAR(20) NULL, created_at. Unique index `(user_id, LOWER(name))`.

`transaction_tags`: transaction_id (FK → transactions, CASCADE), tag_id (FK → tags, CASCADE), PK `(transaction_id, tag_id)`. Service checks the tag belongs to the same user.

### 12. `savings_goals`
| Column        | Type          | Rule |
| ------------- | ------------- | ---- |
| id            | BIGINT        | PK |
| user_id       | BIGINT        | FK → users |
| name          | VARCHAR(100)  | NOT NULL, unique per user (case-insensitive) |
| target_amount | NUMERIC(19,4) | > 0, base currency |
| target_date   | DATE          | NULL |
| icon / color  | VARCHAR       | NULL |
| status        | VARCHAR(20)   | 'ACTIVE' / 'COMPLETED' / 'ARCHIVED' |
| completed_at  | TIMESTAMPTZ   | NULL |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL |

Saved amount is **calculated**, not stored: Σ EXPENSE (Savings) − Σ INCOME (Savings Withdrawal) for that `goal_id`. A goal with transactions can be archived, not deleted.

### 13. `user_banks`
| Column     | Type        | Rule |
| ---------- | ----------- | ---- |
| id         | BIGINT      | PK |
| user_id    | BIGINT      | FK → users |
| bank_code  | VARCHAR(20) | 'SBI' / 'HDFC' / 'ICICI' / 'OTHER' |
| nickname   | VARCHAR(60) | NULL (e.g. "Salary account") |
| created_at | TIMESTAMPTZ | NOT NULL |

Unique `(user_id, bank_code, nickname)`. Supported bank list lives in code (enum); adding a bank = new parser + enum value + migration updating the CHECK.

### 14. `statement_imports`
| Column         | Type         | Rule |
| -------------- | ------------ | ---- |
| id             | BIGINT       | PK |
| user_id        | BIGINT       | FK → users |
| user_bank_id   | BIGINT       | NULL, FK → user_banks ON DELETE SET NULL |
| parser_used    | VARCHAR(20)  | 'SBI' / 'HDFC' / 'ICICI' / 'GENERIC' |
| file_name      | VARCHAR(255) | NOT NULL |
| status         | VARCHAR(20)  | 'PREVIEW' / 'COMPLETED' / 'CANCELLED' / 'FAILED' |
| total_rows     | INTEGER      | NOT NULL, default 0 |
| imported_rows  | INTEGER      | NOT NULL, default 0 |
| duplicate_rows | INTEGER      | NOT NULL, default 0 |
| error_message  | VARCHAR(500) | NULL |
| created_at     | TIMESTAMPTZ  | NOT NULL |
| completed_at   | TIMESTAMPTZ  | NULL |

### 15. `statement_import_rows` (preview staging)
| Column                | Type          | Rule |
| --------------------- | ------------- | ---- |
| id                    | BIGINT        | PK |
| import_id             | BIGINT        | FK → statement_imports, CASCADE |
| row_number            | INTEGER       | NOT NULL |
| transaction_date      | DATE          | NULL if unparseable |
| description           | VARCHAR(500)  | NULL |
| amount                | NUMERIC(19,4) | NULL |
| type                  | VARCHAR(20)   | 'INCOME' / 'EXPENSE' / NULL |
| category_id           | BIGINT        | NULL, FK → categories (suggested or user-chosen) |
| import_hash           | VARCHAR(64)   | NULL |
| is_duplicate          | BOOLEAN       | NOT NULL, default FALSE |
| is_selected           | BOOLEAN       | NOT NULL, default TRUE (FALSE for duplicates/errors) |
| error_message         | VARCHAR(300)  | NULL |

Imported transactions use INR (SBI, HDFC and ICICI statements are in INR). Rows are deleted by the cleanup job 7 days after the import is completed or cancelled.

---

## Phase 3 table

### 16. `transaction_attachments`
| Column            | Type         | Rule |
| ----------------- | ------------ | ---- |
| id                | BIGINT       | PK |
| transaction_id    | BIGINT       | FK → transactions, CASCADE |
| user_id           | BIGINT       | FK → users |
| original_name     | VARCHAR(255) | NOT NULL |
| storage_key       | VARCHAR(255) | NOT NULL, UNIQUE (UUID-based) |
| content_type      | VARCHAR(50)  | 'image/jpeg' / 'image/png' / 'application/pdf' |
| size_bytes        | INTEGER      | > 0, ≤ 5 MB |
| created_at        | TIMESTAMPTZ  | NOT NULL |

Max 3 per transaction (service check). When a transaction is deleted, the stored files are deleted by the service after the DB commit.

---

## Relationships

```
users 1──* email_verifications, refresh_tokens, notifications
users 1──* categories 1──* transactions *──1 currencies
users 1──* budgets *──0..1 categories
users 1──* recurring_rules 1──* transactions
users 1──* savings_goals 1──* transactions          (Phase 2)
users 1──* tags *──* transactions (transaction_tags) (Phase 2)
users 1──* user_banks 1──* statement_imports 1──* statement_import_rows (Phase 2)
statement_imports 1──* transactions                 (Phase 2)
transactions 1──* transaction_attachments           (Phase 3)
currencies 1──* exchange_rates
users *──1 currencies (base_currency)
```

## Migration plan

| File | Phase | Contents |
| ---- | ----- | -------- |
| `V1__init_schema.sql`          | MVP | users, email_verifications, refresh_tokens, currencies, exchange_rates, categories, recurring_rules, transactions, budgets, notifications |
| `V2__seed_currencies.sql`      | MVP | 8 currencies + INR rate = 1 |
| `V3__tags_and_goals.sql`       | Phase 2 | tags, transaction_tags, savings_goals, `transactions.goal_id` |
| `V4__statement_import.sql`     | Phase 2 | user_banks, statement_imports, statement_import_rows, `transactions.import_id`, `import_hash` |
| `V5__attachments.sql`          | Phase 3 | transaction_attachments |

Default and system categories are created per user by the registration service, not by migrations.
