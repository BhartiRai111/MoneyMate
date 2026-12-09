# MoneyMate – Product Requirements Document (v1.1)

## 1. Objective

A secure personal finance management platform where users can manage income, expenses, budgets, savings goals and financial reports across multiple currencies.

## 2. Final configuration

| Setting               | Decision                                   |
| --------------------- | ------------------------------------------ |
| Scope                 | Personal finance (single user per account) |
| Base currency         | INR (user can change later)                |
| Transaction currency  | Multi-currency (ISO 4217 codes)            |
| Email verification    | 6-digit OTP via email                      |
| Session               | JWT access token + refresh token           |
| Exchange rate policy  | Live rates (latest available rate)         |
| Login protection      | Progressive lockout (see §3.A)             |
| Architecture          | Modular monolith                           |

## 3. Functional requirements

### A. Authentication, account and security

- Register with name, email and password.
- Verify email with a 6-digit OTP before first login.
- Login / logout with JWT access token and refresh token.
- Forgot password and reset password (email OTP).
- Profile: name, base currency, theme (Light / Dark / System).
- **Active sessions:** list logged-in devices (browser, IP, last used) and log out any one or all others.

**Progressive login lockout**

| Level | Wrong attempts allowed | Lock duration |
| ----- | ---------------------- | ------------- |
| 0     | 3                      | 30 seconds    |
| 1     | 2                      | 30 minutes    |
| 2     | 1                      | 1 hour        |
| 3+    | 1                      | 1 day         |

Rules:
- A successful login resets level and attempt count to 0.
- A successful password reset also unlocks the account and resets the level (so a stranger cannot keep the real user locked out).
- If there is no wrong attempt for 24 hours, the level goes back to 0.
- Lock of 30 minutes or longer sends a security alert email.
- While locked, the API returns `429` with `lockedUntil`; the login page shows a countdown and disables the button.
- Login error messages never reveal whether the email exists.

### B. Dashboard
- Total income, total expenses, balance, savings amount and savings rate.
- Income vs expense chart, category-wise expense chart.
- Recent transactions, upcoming bills, savings goal progress.

### C. Transactions
- Add, edit, delete income and expense.
- Search and filters (date range, type, category, tag, currency), pagination.
- Description, transaction date, tags, optional savings goal, optional receipts.

### D. Categories
Default expense categories: Food, Shopping, Travel, Rent, Healthcare, Education, Entertainment, Bills, Other.
Default income categories: Salary, Freelancing, Business, Investment, Gift, Other.
System categories (cannot be edited or deleted): **Savings** (expense) and **Savings Withdrawal** (income), used only for goals.
- Users can create, rename and archive their own categories.
- A category that has transactions is archived, never hard-deleted.

### E. Budgets
- One overall monthly budget and optional category-wise monthly budgets, in the base currency.
- Usage percentage and remaining amount.
- Notification at 80% and 100% usage.
- Savings category transactions are not counted against budgets.

### F. Multi-currency
- Each transaction stores its original amount and currency.
- Dashboard, budgets and reports are shown in the base currency using the latest rate.
- Converted amounts are labelled "approx., at current rates".

### G. Recurring transactions and bill reminders
One feature, two modes:
- **AUTO_ADD** – a transaction is created automatically on each due date (salary, rent, subscriptions).
- **REMIND_ONLY** – only a reminder notification is sent N days before the due date (electricity bill with variable amount); the user adds the transaction with one click from the reminder.
- Frequency: daily, weekly, monthly, yearly, with "every N" interval, start date and optional end date.
- Monthly rules on the 29th–31st fall on the last day of shorter months.
- Pause / resume / delete a rule. Deleting a rule never deletes transactions it already created.
- Upcoming bills list on the dashboard.

### H. Savings goals
- Create a goal: name, target amount (base currency), optional target date, icon, color.
- Add money to a goal = an expense transaction in the **Savings** category linked to the goal.
- Withdraw from a goal = an income transaction in **Savings Withdrawal** linked to the goal.
- Goal contributions must be in the base currency.
- Progress = deposits − withdrawals; shows percentage and the monthly amount needed to reach the target date.
- Notification when a goal is completed.
- Savings transactions reduce the balance but are excluded from spending/income analysis and budgets; the dashboard shows "Saved this month" separately.

### I. Tags
- Free-form tags per user (e.g. `goa-trip`), many tags per transaction.
- Filter transactions and see totals by tag.

### J. Bank statement import (CSV / Excel)
- **My Banks** in settings: the user adds one or more banks they use.
- Upload a statement (`.csv`, `.xlsx`), choose which of their banks it belongs to; the matching bank parser reads it.
- First release supports **SBI, HDFC and ICICI** formats; banks are added later as new parser classes. Unsupported banks use **generic mode**, where the user maps columns (date, description, debit, credit / amount).
- Preview screen before saving: each row shows date, description, amount, type, suggested category; duplicate rows are flagged and unselected by default; user can change category or skip rows.
- Import only after the user confirms. Import history is kept.
- PDF statements are not supported.
- Only dummy statement files are used for development and tests; real statements are never committed.

### K. Receipts
- Attach up to 3 files per transaction: JPEG, PNG or PDF, max 5 MB each.
- Files are downloaded only through an authenticated API (never a public URL).
- Local disk storage in development, cloud storage (Cloudinary or S3) in deployment.

### L. Reports
- Monthly and yearly reports, income vs expense, category-wise and tag-wise spending, savings trends.
- CSV export.

### M. UI
- Dark mode (Light / Dark / System), remembered per user.
- Responsive layout for mobile, tablet and desktop.

### N. Notifications
Budget warning / exceeded, bill reminder, recurring transaction added, goal completed, security alert.

## 4. Non-functional requirements

| Requirement        | Implementation                          |
| ------------------ | --------------------------------------- |
| Security           | Spring Security + JWT, progressive lockout |
| Password storage   | BCrypt                                  |
| Validation         | Jakarta Bean Validation                 |
| Data integrity     | Foreign keys, check and unique constraints |
| Data privacy       | Every query scoped to the logged-in user |
| File safety        | Type checked by content (not just extension), size limit, private storage |
| Error handling     | Global exception handler, consistent error response |
| Performance        | Pagination, indexes on user_id + date   |
| Schema changes     | Flyway migrations only                  |
| Testing            | Unit (JUnit 5 + Mockito), API (Postman) |

## 5. Release phases

| Phase   | Features |
| ------- | -------- |
| **MVP** | Auth + OTP, progressive lockout, active sessions, categories, transactions, budgets, multi-currency, dashboard, reports + CSV export, recurring transactions + bill reminders, notifications, dark mode, responsive UI |
| **Phase 2** | Tags, savings goals, bank statement import |
| **Phase 3** | Receipts |

The database schema for all phases is designed now; tables for later phases are added in their own Flyway migrations when that phase starts.

## 6. Out of scope

- Family / shared accounts, expense splitting
- Accounts / wallets and transfers between them
- Live bank sync, PDF statement parsing
- AI features (category suggestion, insights)
- Refunds as a separate transaction type
