# MoneyMate

A full-stack personal finance management application with JWT authentication, email OTP verification, multi-currency transactions, budgeting and financial analytics.

> Status: **MVP complete (Phases 1-8): setup, UI shell, authentication, categories, transactions, dashboard with live rates, budgets, notifications, recurring transactions, reports and CSV export.** Next: Phase 2 features (tags, savings goals, bank statement import).

## Features (planned)

- Registration with 6-digit email OTP verification
- JWT access token + refresh token (HttpOnly cookie) sessions, active session management
- Progressive login lockout (30 s → 30 min → 1 h → 1 day) with security alert emails
- Income and expense tracking with categories and tags
- Multi-currency transactions with INR as the base reporting currency
- Recurring transactions and bill reminders
- Monthly overall and category-wise budgets with alerts
- Savings goals linked to transactions
- Bank statement import (SBI, HDFC, ICICI + generic CSV/Excel mapping) with duplicate detection
- Receipt attachments
- Dashboard, monthly/yearly reports and CSV export
- Dark mode and responsive UI

## Tech stack

| Layer      | Technology                                         |
| ---------- | -------------------------------------------------- |
| Frontend   | React + Vite, JavaScript, Tailwind CSS, shadcn/ui  |
| Charts     | Recharts                                           |
| Backend    | Java 21, Spring Boot, Spring Security, JWT         |
| Data       | PostgreSQL, Spring Data JPA, Hibernate, Flyway     |
| Testing    | JUnit 5, Mockito, Postman                          |
| DevOps     | Docker, Docker Compose                             |

## Repository structure

```
MoneyMate/
├── frontend/            # React + Vite app
├── backend/             # Spring Boot app
├── docs/
│   ├── PRD.md
│   ├── ARCHITECTURE.md
│   ├── DATABASE_DESIGN.md
│   └── API_DOCUMENTATION.md
├── docker-compose.yml   # Local PostgreSQL
├── .env.example
└── README.md
```

## Local setup

### 1. Start PostgreSQL

```bash
cp .env.example .env      # then edit the password
docker compose up -d
```

Set `POSTGRES_PASSWORD` and `JWT_SECRET` in `.env` (see comments inside).

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

Details: [`docs/SETUP_BACKEND.md`](docs/SETUP_BACKEND.md). In development the OTP code is printed in the backend console.

### 3. Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Details: [`docs/SETUP_FRONTEND.md`](docs/SETUP_FRONTEND.md). Open http://localhost:5173.

## Branch strategy

- `main` – stable code
- `develop` – integration branch
- `feature/<name>` – individual features, merged into `develop`

## Documentation

See the [`docs/`](docs) folder for requirements, architecture, database design and API contracts.
