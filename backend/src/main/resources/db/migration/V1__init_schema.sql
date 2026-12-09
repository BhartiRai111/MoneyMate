-- MoneyMate V1: MVP schema (see docs/DATABASE_DESIGN.md)
-- Phase 2/3 tables and the transactions.goal_id / import_* columns come in V3-V5.

-- ---------------------------------------------------------------- currencies
CREATE TABLE currencies (
    code           VARCHAR(3)  PRIMARY KEY,
    name           VARCHAR(80) NOT NULL,
    symbol         VARCHAR(8)  NOT NULL,
    decimal_places SMALLINT    NOT NULL DEFAULT 2,
    is_active      BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_currencies_code CHECK (code ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_currencies_decimals CHECK (decimal_places BETWEEN 0 AND 4)
);

-- --------------------------------------------------------------------- users
CREATE TABLE users (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name             VARCHAR(100) NOT NULL,
    email                 VARCHAR(255) NOT NULL,
    password_hash         VARCHAR(255) NOT NULL,
    email_verified        BOOLEAN      NOT NULL DEFAULT FALSE,
    base_currency         VARCHAR(3)   NOT NULL DEFAULT 'INR' REFERENCES currencies (code),
    theme                 VARCHAR(10)  NOT NULL DEFAULT 'SYSTEM',
    failed_login_attempts SMALLINT     NOT NULL DEFAULT 0,
    lockout_level         SMALLINT     NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    last_failed_login_at  TIMESTAMPTZ,
    is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_users_theme CHECK (theme IN ('LIGHT', 'DARK', 'SYSTEM')),
    CONSTRAINT ck_users_failed_attempts CHECK (failed_login_attempts >= 0),
    CONSTRAINT ck_users_lockout_level CHECK (lockout_level BETWEEN 0 AND 3)
);
CREATE UNIQUE INDEX uq_users_email_lower ON users (LOWER(email));

-- ------------------------------------------------------- email_verifications
CREATE TABLE email_verifications (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    purpose             VARCHAR(20)  NOT NULL,
    otp_hash            VARCHAR(255) NOT NULL,
    expires_at          TIMESTAMPTZ  NOT NULL,
    attempts            SMALLINT     NOT NULL DEFAULT 0,
    resend_available_at TIMESTAMPTZ  NOT NULL,
    used_at             TIMESTAMPTZ,
    invalidated_at      TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_email_verifications_purpose CHECK (purpose IN ('REGISTRATION', 'PASSWORD_RESET')),
    CONSTRAINT ck_email_verifications_attempts CHECK (attempts BETWEEN 0 AND 5)
);
CREATE INDEX ix_email_verifications_user ON email_verifications (user_id, purpose, created_at DESC);

-- ------------------------------------------------------------ refresh_tokens
CREATE TABLE refresh_tokens (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash   VARCHAR(255) NOT NULL,
    user_agent   VARCHAR(300),
    ip_address   VARCHAR(45),
    last_used_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at   TIMESTAMPTZ  NOT NULL,
    revoked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash)
);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id);

-- ------------------------------------------------------------ exchange_rates
CREATE TABLE exchange_rates (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    currency_code VARCHAR(3)    NOT NULL REFERENCES currencies (code),
    rate_to_inr   NUMERIC(20,8) NOT NULL,
    provider      VARCHAR(100)  NOT NULL,
    fetched_at    TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_exchange_rates_rate CHECK (rate_to_inr > 0)
);
CREATE INDEX ix_exchange_rates_latest ON exchange_rates (currency_code, fetched_at DESC);

-- ---------------------------------------------------------------- categories
CREATE TABLE categories (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        VARCHAR(80) NOT NULL,
    type        VARCHAR(20) NOT NULL,
    icon        VARCHAR(50),
    color       VARCHAR(20),
    is_default  BOOLEAN     NOT NULL DEFAULT FALSE,
    is_system   BOOLEAN     NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_categories_type CHECK (type IN ('INCOME', 'EXPENSE')),
    -- target of the composite foreign keys in transactions / budgets / recurring_rules
    CONSTRAINT uq_categories_id_user_type UNIQUE (id, user_id, type)
);
CREATE UNIQUE INDEX uq_categories_user_type_name ON categories (user_id, type, LOWER(name));

-- ----------------------------------------------------------- recurring_rules
CREATE TABLE recurring_rules (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id            BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category_id        BIGINT        NOT NULL,
    type               VARCHAR(20)   NOT NULL,
    currency_code      VARCHAR(3)    NOT NULL REFERENCES currencies (code),
    amount             NUMERIC(19,4),
    description        VARCHAR(500),
    mode               VARCHAR(20)   NOT NULL,
    frequency          VARCHAR(10)   NOT NULL,
    interval_count     SMALLINT      NOT NULL DEFAULT 1,
    day_of_month       SMALLINT,
    start_date         DATE          NOT NULL,
    end_date           DATE,
    next_run_date      DATE          NOT NULL,
    remind_days_before SMALLINT      NOT NULL DEFAULT 3,
    last_reminded_for  DATE,
    is_active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    -- the category must belong to the same user and have the same type
    CONSTRAINT fk_recurring_rules_category FOREIGN KEY (category_id, user_id, type)
        REFERENCES categories (id, user_id, type) ON DELETE RESTRICT,
    CONSTRAINT ck_recurring_rules_type CHECK (type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT ck_recurring_rules_mode CHECK (mode IN ('AUTO_ADD', 'REMIND_ONLY')),
    CONSTRAINT ck_recurring_rules_frequency CHECK (frequency IN ('DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY')),
    CONSTRAINT ck_recurring_rules_interval CHECK (interval_count BETWEEN 1 AND 12),
    CONSTRAINT ck_recurring_rules_day CHECK (day_of_month IS NULL OR day_of_month BETWEEN 1 AND 31),
    -- AUTO_ADD needs an amount; REMIND_ONLY may leave it empty (variable bills)
    CONSTRAINT ck_recurring_rules_amount CHECK (
        (mode = 'AUTO_ADD' AND amount IS NOT NULL AND amount > 0)
        OR (mode = 'REMIND_ONLY' AND (amount IS NULL OR amount > 0))),
    CONSTRAINT ck_recurring_rules_dates CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_recurring_rules_remind CHECK (remind_days_before BETWEEN 0 AND 30)
);
CREATE INDEX ix_recurring_rules_due ON recurring_rules (is_active, next_run_date);
CREATE INDEX ix_recurring_rules_user ON recurring_rules (user_id);

-- ------------------------------------------------------------- transactions
CREATE TABLE transactions (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id           BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category_id       BIGINT        NOT NULL,
    currency_code     VARCHAR(3)    NOT NULL REFERENCES currencies (code),
    amount            NUMERIC(19,4) NOT NULL,
    type              VARCHAR(20)   NOT NULL,
    description       VARCHAR(500),
    transaction_date  DATE          NOT NULL,
    source            VARCHAR(20)   NOT NULL DEFAULT 'MANUAL',
    recurring_rule_id BIGINT        REFERENCES recurring_rules (id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    -- same user AND same type as the category (one constraint enforces both rules)
    CONSTRAINT fk_transactions_category FOREIGN KEY (category_id, user_id, type)
        REFERENCES categories (id, user_id, type) ON DELETE RESTRICT,
    CONSTRAINT ck_transactions_type CHECK (type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT ck_transactions_amount CHECK (amount > 0),
    CONSTRAINT ck_transactions_source CHECK (source IN ('MANUAL', 'RECURRING', 'IMPORT'))
);
CREATE INDEX ix_transactions_user_date ON transactions (user_id, transaction_date DESC);
CREATE INDEX ix_transactions_user_category ON transactions (user_id, category_id);
-- a recurring rule can never create two transactions for the same date (job re-runs are safe)
CREATE UNIQUE INDEX uq_transactions_rule_date ON transactions (recurring_rule_id, transaction_date)
    WHERE recurring_rule_id IS NOT NULL;

-- ------------------------------------------------------------------- budgets
CREATE TABLE budgets (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category_id   BIGINT,                 -- NULL = overall monthly budget
    category_type VARCHAR(20),            -- 'EXPENSE' when category_id is set
    amount        NUMERIC(19,4) NOT NULL, -- in the user's base currency
    month         SMALLINT      NOT NULL,
    year          SMALLINT      NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    -- not enforced while category_id / category_type are NULL (overall budget)
    CONSTRAINT fk_budgets_category FOREIGN KEY (category_id, user_id, category_type)
        REFERENCES categories (id, user_id, type) ON DELETE CASCADE,
    CONSTRAINT ck_budgets_category CHECK (
        (category_id IS NULL AND category_type IS NULL)
        OR (category_id IS NOT NULL AND category_type = 'EXPENSE')),
    CONSTRAINT ck_budgets_amount CHECK (amount > 0),
    CONSTRAINT ck_budgets_month CHECK (month BETWEEN 1 AND 12),
    CONSTRAINT ck_budgets_year CHECK (year BETWEEN 2000 AND 2100),
    -- NULLS NOT DISTINCT (PostgreSQL 15+): only one overall budget per user per month
    CONSTRAINT uq_budgets_period UNIQUE NULLS NOT DISTINCT (user_id, category_id, month, year)
);

-- ------------------------------------------------------------- notifications
CREATE TABLE notifications (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title      VARCHAR(150) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    type       VARCHAR(30)  NOT NULL,
    ref_id     BIGINT,
    is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_notifications_type CHECK (type IN (
        'BUDGET_WARNING', 'BUDGET_EXCEEDED', 'BILL_REMINDER',
        'RECURRING_ADDED', 'GOAL_COMPLETED', 'SECURITY_ALERT'))
);
CREATE INDEX ix_notifications_user ON notifications (user_id, is_read, created_at DESC);
