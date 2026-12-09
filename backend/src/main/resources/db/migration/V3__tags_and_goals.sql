-- Phase 2: tags, savings goals, and the link from transactions to a goal.

-- --------------------------------------------------------------------- tags
CREATE TABLE tags (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name       VARCHAR(40) NOT NULL,
    color      VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_tags_user_name ON tags (user_id, LOWER(name));

CREATE TABLE transaction_tags (
    transaction_id BIGINT NOT NULL REFERENCES transactions (id) ON DELETE CASCADE,
    tag_id         BIGINT NOT NULL REFERENCES tags (id) ON DELETE CASCADE,
    PRIMARY KEY (transaction_id, tag_id)
);
CREATE INDEX ix_transaction_tags_tag ON transaction_tags (tag_id);

-- ------------------------------------------------------------- savings_goals
CREATE TABLE savings_goals (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name          VARCHAR(100)  NOT NULL,
    target_amount NUMERIC(19,4) NOT NULL,
    target_date   DATE,
    icon          VARCHAR(50),
    color         VARCHAR(20),
    status        VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    completed_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_savings_goals_amount CHECK (target_amount > 0),
    CONSTRAINT ck_savings_goals_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'ARCHIVED')),
    -- target of the composite foreign key in transactions (a transaction can only point at its owner's goal)
    CONSTRAINT uq_savings_goals_id_user UNIQUE (id, user_id)
);
CREATE UNIQUE INDEX uq_savings_goals_user_name ON savings_goals (user_id, LOWER(name));

-- ------------------------------------------- transactions: optional goal link
-- The saved amount of a goal is calculated from these rows, never stored.
ALTER TABLE transactions ADD COLUMN goal_id BIGINT;
ALTER TABLE transactions ADD CONSTRAINT fk_transactions_goal
    FOREIGN KEY (goal_id, user_id) REFERENCES savings_goals (id, user_id) ON DELETE RESTRICT;
CREATE INDEX ix_transactions_goal ON transactions (goal_id) WHERE goal_id IS NOT NULL;
