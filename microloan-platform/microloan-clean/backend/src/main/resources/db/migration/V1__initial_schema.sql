-- ============================================================
-- V1__initial_schema.sql
-- MicroLoan Management System — Full Database Schema
-- ============================================================

-- Enable UUID generation
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================
-- USERS
-- ============================================================
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255) UNIQUE NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    phone           VARCHAR(30),
    national_id     VARCHAR(50),
    address         TEXT,
    role            VARCHAR(20) NOT NULL DEFAULT 'BORROWER'
                    CHECK (role IN ('ADMIN','BORROWER')),
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role  ON users(role);

-- ============================================================
-- WALLET ACCOUNTS
-- ============================================================
CREATE TABLE wallet_accounts (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID UNIQUE NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    account_number VARCHAR(20) UNIQUE NOT NULL,
    balance        NUMERIC(15,2) NOT NULL DEFAULT 0.00
                   CHECK (balance >= -1),          -- allow small rounding
    currency       CHAR(3) NOT NULL DEFAULT 'ZAR',
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    version        BIGINT NOT NULL DEFAULT 0,       -- optimistic locking
    created_at     TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP
);

CREATE INDEX idx_wallet_user ON wallet_accounts(user_id);

-- ============================================================
-- LEDGER TRANSACTIONS  (IMMUTABLE — NO UPDATE / DELETE)
-- ============================================================
CREATE TABLE ledger_transactions (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wallet_id      UUID NOT NULL REFERENCES wallet_accounts(id),
    type           VARCHAR(20) NOT NULL
                   CHECK (type IN ('CREDIT','DEBIT','ADJUSTMENT','REVERSAL')),
    amount         NUMERIC(15,2) NOT NULL CHECK (amount > 0),
    balance_before NUMERIC(15,2) NOT NULL,
    balance_after  NUMERIC(15,2) NOT NULL,
    reference_id   UUID,
    reference_type VARCHAR(50),
    description    TEXT,
    created_by     UUID REFERENCES users(id),
    created_at     TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Enforce immutability at DB level
CREATE RULE no_update_ledger AS ON UPDATE TO ledger_transactions DO INSTEAD NOTHING;
CREATE RULE no_delete_ledger AS ON DELETE TO ledger_transactions DO INSTEAD NOTHING;

CREATE INDEX idx_ledger_wallet    ON ledger_transactions(wallet_id);
CREATE INDEX idx_ledger_created   ON ledger_transactions(created_at DESC);
CREATE INDEX idx_ledger_reference ON ledger_transactions(reference_id);
CREATE INDEX idx_ledger_type      ON ledger_transactions(type);

-- ============================================================
-- BANK STATEMENT DOCUMENTS
-- ============================================================
CREATE TABLE bank_statement_documents (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    original_file_name     VARCHAR(500) NOT NULL,
    stored_file_path       TEXT NOT NULL,
    file_type              VARCHAR(10) NOT NULL CHECK (file_type IN ('PDF','CSV','UNKNOWN')),
    file_size_bytes        BIGINT,
    period_month           INTEGER NOT NULL CHECK (period_month BETWEEN 1 AND 12),
    period_year            INTEGER NOT NULL CHECK (period_year >= 2000),
    processing_status      VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                           CHECK (processing_status IN ('PENDING','PROCESSING','COMPLETED','FAILED')),
    processing_error       TEXT,
    transactions_extracted INTEGER DEFAULT 0,
    uploaded_at            TIMESTAMP NOT NULL DEFAULT NOW(),
    processed_at           TIMESTAMP,
    UNIQUE (user_id, period_year, period_month)
);

CREATE INDEX idx_stmt_user   ON bank_statement_documents(user_id);
CREATE INDEX idx_stmt_period ON bank_statement_documents(user_id, period_year DESC, period_month DESC);
CREATE INDEX idx_stmt_status ON bank_statement_documents(processing_status);

-- ============================================================
-- BANK TRANSACTIONS  (extracted from statements)
-- ============================================================
CREATE TABLE bank_transactions (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id      UUID NOT NULL REFERENCES bank_statement_documents(id) ON DELETE CASCADE,
    user_id          UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    transaction_date DATE NOT NULL,
    description      VARCHAR(1000) NOT NULL,
    amount           NUMERIC(15,2) NOT NULL CHECK (amount >= 0),
    running_balance  NUMERIC(15,2),
    direction        VARCHAR(10) NOT NULL CHECK (direction IN ('CREDIT','DEBIT')),
    category         VARCHAR(30) NOT NULL DEFAULT 'OTHER'
                     CHECK (category IN (
                         'SALARY','RENT','GROCERIES','TRANSPORT','SUBSCRIPTION',
                         'LOAN_REPAYMENT','INSURANCE','ENTERTAINMENT','MEDICAL','SAVINGS','OTHER'
                     )),
    is_salary        BOOLEAN NOT NULL DEFAULT FALSE,
    is_recurring     BOOLEAN NOT NULL DEFAULT FALSE,
    is_overdraft     BOOLEAN NOT NULL DEFAULT FALSE,
    merchant_name    VARCHAR(255)
);

CREATE INDEX idx_bank_tx_user     ON bank_transactions(user_id);
CREATE INDEX idx_bank_tx_doc      ON bank_transactions(document_id);
CREATE INDEX idx_bank_tx_date     ON bank_transactions(transaction_date DESC);
CREATE INDEX idx_bank_tx_category ON bank_transactions(user_id, category);
CREATE INDEX idx_bank_tx_salary   ON bank_transactions(user_id, is_salary);

-- ============================================================
-- AFFORDABILITY PROFILES
-- ============================================================
CREATE TABLE affordability_profiles (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    avg_monthly_income    NUMERIC(15,2),
    avg_monthly_expenses  NUMERIC(15,2),
    disposable_income     NUMERIC(15,2),
    max_repayment_amount  NUMERIC(15,2),
    max_loan_amount       NUMERIC(15,2),
    overdraft_count       INTEGER DEFAULT 0,
    months_analyzed       INTEGER,
    income_stability_score INTEGER CHECK (income_stability_score BETWEEN 0 AND 100),
    eligible              BOOLEAN,
    rejection_reason      TEXT,
    calculated_at         TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_afford_user ON affordability_profiles(user_id);
CREATE INDEX idx_afford_date ON affordability_profiles(user_id, calculated_at DESC);

-- ============================================================
-- RISK SCORES
-- ============================================================
CREATE TABLE risk_scores (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    score             INTEGER NOT NULL CHECK (score BETWEEN 0 AND 100),
    risk_level        VARCHAR(20) NOT NULL
                      CHECK (risk_level IN ('LOW_RISK','MEDIUM_RISK','HIGH_RISK')),
    income_stability  INTEGER,
    overdraft_penalty INTEGER,
    debt_ratio_score  INTEGER,
    savings_behavior  INTEGER,
    debt_ratio        NUMERIC(7,4),
    score_breakdown   JSONB,
    generated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_risk_user ON risk_scores(user_id);
CREATE INDEX idx_risk_date ON risk_scores(user_id, generated_at DESC);

-- ============================================================
-- LOANS
-- ============================================================
CREATE TABLE loans (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users(id),
    reviewed_by         UUID REFERENCES users(id),
    requested_amount    NUMERIC(15,2) NOT NULL CHECK (requested_amount > 0),
    approved_amount     NUMERIC(15,2) CHECK (approved_amount > 0),
    interest_rate       NUMERIC(7,4),
    term_months         INTEGER CHECK (term_months BETWEEN 1 AND 60),
    monthly_installment NUMERIC(15,2),
    outstanding_balance NUMERIC(15,2),
    total_repayable     NUMERIC(15,2),
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                        CHECK (status IN ('PENDING','APPROVED','ACTIVE','COMPLETED','DEFAULTED','REJECTED')),
    purpose             TEXT,
    rejection_reason    TEXT,
    admin_notes         TEXT,
    applied_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    approved_at         TIMESTAMP,
    disbursed_at        TIMESTAMP,
    completed_at        TIMESTAMP
);

CREATE INDEX idx_loans_user   ON loans(user_id);
CREATE INDEX idx_loans_status ON loans(status);
CREATE INDEX idx_loans_applied ON loans(applied_at DESC);

-- ============================================================
-- REPAYMENTS
-- ============================================================
CREATE TABLE repayments (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id              UUID NOT NULL REFERENCES loans(id) ON DELETE CASCADE,
    installment_number   INTEGER NOT NULL,
    due_date             DATE NOT NULL,
    principal_component  NUMERIC(15,2) NOT NULL,
    interest_component   NUMERIC(15,2) NOT NULL,
    total_amount         NUMERIC(15,2) NOT NULL,
    paid_amount          NUMERIC(15,2) NOT NULL DEFAULT 0.00,
    status               VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                         CHECK (status IN ('PENDING','PAID','FAILED','OVERDUE','PARTIAL')),
    paid_at              TIMESTAMP,
    retry_count          INTEGER NOT NULL DEFAULT 0,
    failure_reason       TEXT,
    last_retry_at        TIMESTAMP,
    UNIQUE(loan_id, installment_number)
);

CREATE INDEX idx_repay_loan       ON repayments(loan_id);
CREATE INDEX idx_repay_due_date   ON repayments(due_date);
CREATE INDEX idx_repay_status     ON repayments(status);
CREATE INDEX idx_repay_due_status ON repayments(due_date, status);

-- ============================================================
-- NOTIFICATIONS
-- ============================================================
CREATE TABLE notifications (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type         VARCHAR(50) NOT NULL,
    title        VARCHAR(255) NOT NULL,
    message      TEXT NOT NULL,
    read         BOOLEAN NOT NULL DEFAULT FALSE,
    email_sent   BOOLEAN NOT NULL DEFAULT FALSE,
    sms_sent     BOOLEAN NOT NULL DEFAULT FALSE,
    reference_id UUID,
    sent_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notif_user   ON notifications(user_id);
CREATE INDEX idx_notif_unread ON notifications(user_id, read) WHERE read = FALSE;
CREATE INDEX idx_notif_sent   ON notifications(sent_at DESC);

-- ============================================================
-- AUDIT LOG  (system-wide audit trail)
-- ============================================================
CREATE TABLE audit_log (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID REFERENCES users(id),
    action      VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50),
    entity_id   UUID,
    old_value   JSONB,
    new_value   JSONB,
    ip_address  VARCHAR(50),
    user_agent  TEXT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_user   ON audit_log(user_id);
CREATE INDEX idx_audit_entity ON audit_log(entity_type, entity_id);
CREATE INDEX idx_audit_date   ON audit_log(created_at DESC);

-- ============================================================
-- SEED: Default admin user (password: Admin@12345)
-- ============================================================
INSERT INTO users (id, email, password_hash, full_name, role, active, email_verified)
VALUES (
    gen_random_uuid(),
    'admin@microlend.com',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/iewWFLvqTU4mL3H..',
    'System Admin',
    'ADMIN',
    TRUE,
    TRUE
);
