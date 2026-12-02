-- ====================================================================
-- FRAUDGUARD AI - Enterprise Fraud Detection System Database Schema
-- Pure Standard JDBC (H2 Embedded / MySQL / PostgreSQL Compatible)
-- ====================================================================

-- 1. USERS TABLE
CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'USER')),
    email VARCHAR(100) NOT NULL UNIQUE,
    account_status VARCHAR(20) DEFAULT 'ACTIVE',
    risk_classification VARCHAR(20) DEFAULT 'LOW',
    failed_login_attempts INT DEFAULT 0,
    locked_until TIMESTAMP NULL,
    last_login_at TIMESTAMP NULL,
    last_login_ip VARCHAR(45),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE users ADD COLUMN IF NOT EXISTS account_status VARCHAR(20) DEFAULT 'ACTIVE';
ALTER TABLE users ADD COLUMN IF NOT EXISTS risk_classification VARCHAR(20) DEFAULT 'LOW';
ALTER TABLE users ADD COLUMN IF NOT EXISTS failed_login_attempts INT DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_login_at TIMESTAMP NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_login_ip VARCHAR(45);

-- 2. TRANSACTIONS TABLE (Handles Credit Card & Wire Transfers polymorphically)
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id VARCHAR(64) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    amount DECIMAL(15, 2) NOT NULL,
    currency VARCHAR(10) DEFAULT 'USD',
    transaction_type VARCHAR(30) NOT NULL CHECK (transaction_type IN ('CREDIT_CARD', 'WIRE_TRANSFER')),
    location VARCHAR(100) NOT NULL,
    ip_address VARCHAR(45) NOT NULL,
    device_fingerprint VARCHAR(128),
    browser_info VARCHAR(150),
    category VARCHAR(50) DEFAULT 'GENERAL',
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    risk_score DOUBLE DEFAULT 0.0,
    status VARCHAR(20) NOT NULL CHECK (status IN ('APPROVED', 'MONITOR', 'REVIEW', 'BLOCKED')),

    card_number_last4 VARCHAR(4),
    card_network VARCHAR(30),
    cvv_verified BOOLEAN DEFAULT TRUE,
    billing_zip VARCHAR(20),

    recipient_bank VARCHAR(100),
    recipient_account VARCHAR(64),
    swift_code VARCHAR(20),
    wire_purpose VARCHAR(255),

    evaluation_notes TEXT,
    decision_engine VARCHAR(50),

    CONSTRAINT fk_trans_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

ALTER TABLE transactions ADD COLUMN IF NOT EXISTS browser_info VARCHAR(150);

CREATE INDEX IF NOT EXISTS idx_trans_user_time ON transactions(user_id, timestamp);
CREATE INDEX IF NOT EXISTS idx_trans_status ON transactions(status);
CREATE INDEX IF NOT EXISTS idx_trans_risk ON transactions(risk_score);
CREATE INDEX IF NOT EXISTS idx_trans_device ON transactions(device_fingerprint);
CREATE INDEX IF NOT EXISTS idx_trans_location ON transactions(location);

-- 3. SYSTEM CONFIGS TABLE
CREATE TABLE IF NOT EXISTS system_configs (
    config_key VARCHAR(100) PRIMARY KEY,
    config_value VARCHAR(255) NOT NULL,
    updated_by VARCHAR(50) DEFAULT 'SYSTEM',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. FRAUD ALERTS TABLE
CREATE TABLE IF NOT EXISTS fraud_alerts (
    alert_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    alert_reason TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_alert_trans FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id) ON DELETE CASCADE,
    CONSTRAINT fk_alert_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_alert_user ON fraud_alerts(user_id);
CREATE INDEX IF NOT EXISTS idx_alert_unread ON fraud_alerts(is_read);

-- 5. AUDIT LOGS TABLE (Append-Only Immutable Compliance Ledger)
CREATE TABLE IF NOT EXISTS audit_logs (
    audit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action_type VARCHAR(50) NOT NULL,
    performed_by VARCHAR(50) NOT NULL,
    target_id VARCHAR(64),
    details TEXT,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_audit_time ON audit_logs(timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_action ON audit_logs(action_type);

-- 6. USER BEHAVIOR PROFILES TABLE (Phase 1 Behavioral Profiling)
CREATE TABLE IF NOT EXISTS user_behavior_profiles (
    user_id BIGINT PRIMARY KEY,
    tx_count INT DEFAULT 0,
    avg_amount DOUBLE DEFAULT 0.0,
    m2_amount DOUBLE DEFAULT 0.0,
    std_dev_amount DOUBLE DEFAULT 0.0,
    max_amount DOUBLE DEFAULT 0.0,
    common_locations TEXT,
    common_devices TEXT,
    preferred_tx_type VARCHAR(30) DEFAULT 'CREDIT_CARD',
    common_hours VARCHAR(120),
    last_location VARCHAR(100),
    last_tx_timestamp TIMESTAMP NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 7. TRUSTED DEVICES TABLE (Phase 1 & 4 Device Fingerprinting)
CREATE TABLE IF NOT EXISTS trusted_devices (
    device_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    device_fingerprint VARCHAR(128) NOT NULL,
    browser_info VARCHAR(150),
    ip_address VARCHAR(45),
    is_trusted BOOLEAN DEFAULT TRUE,
    first_seen TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_seen TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP NULL,
    CONSTRAINT uq_user_device UNIQUE (user_id, device_fingerprint),
    CONSTRAINT fk_device_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_trusted_dev_user ON trusted_devices(user_id, is_trusted);

-- 8. FRAUD DETECTION RULES TABLE (Phase 3 Dynamic Rule Management)
CREATE TABLE IF NOT EXISTS fraud_detection_rules (
    rule_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_code VARCHAR(50) NOT NULL UNIQUE,
    rule_name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    rule_type VARCHAR(30) NOT NULL CHECK (rule_type IN ('AMOUNT', 'LOCATION', 'VELOCITY', 'DEVICE', 'PATTERN')),
    threshold_value DOUBLE NOT NULL,
    risk_weight DOUBLE NOT NULL,
    priority INT DEFAULT 10,
    is_enabled BOOLEAN DEFAULT TRUE,
    trigger_count INT DEFAULT 0,
    updated_by VARCHAR(50) DEFAULT 'SYSTEM',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 9. TRANSACTION RISK FACTORS TABLE (Phase 4 Explainable Risk Breakdown)
CREATE TABLE IF NOT EXISTS transaction_risk_factors (
    factor_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id VARCHAR(64) NOT NULL,
    factor_code VARCHAR(60) NOT NULL,
    factor_category VARCHAR(40) NOT NULL,
    score_contribution DOUBLE DEFAULT 0.0,
    user_explanation TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_factor_trans FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_risk_factor_tx ON transaction_risk_factors(transaction_id);

-- 10. INVESTIGATION CASES & NOTES (Phase 3 Fraud Investigation Workspace)
CREATE TABLE IF NOT EXISTS investigation_cases (
    case_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    assigned_admin VARCHAR(50),
    case_status VARCHAR(30) NOT NULL CHECK (case_status IN ('OPEN', 'IN_PROGRESS', 'ESCALATED', 'RESOLVED_APPROVED', 'RESOLVED_BLOCKED', 'FALSE_POSITIVE')),
    priority VARCHAR(20) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    resolution_summary TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_case_trans FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id) ON DELETE CASCADE,
    CONSTRAINT fk_case_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_case_status ON investigation_cases(case_status);

CREATE TABLE IF NOT EXISTS investigation_notes (
    note_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id BIGINT NOT NULL,
    author VARCHAR(50) NOT NULL,
    note_text TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_note_case FOREIGN KEY (case_id) REFERENCES investigation_cases(case_id) ON DELETE CASCADE
);

-- 11. SECURITY NOTIFICATIONS TABLE (Phase 4 Security Notification Centre)
CREATE TABLE IF NOT EXISTS security_notifications (
    notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    transaction_id VARCHAR(64),
    notification_type VARCHAR(40) NOT NULL,
    title VARCHAR(140) NOT NULL,
    message TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('INFO', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_notif_user ON security_notifications(user_id, is_read);

-- 12. LOGIN ATTEMPTS TABLE (Phase 5 Authentication Security & Lockout)
CREATE TABLE IF NOT EXISTS login_attempts (
    attempt_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    ip_address VARCHAR(45),
    user_agent VARCHAR(200),
    success BOOLEAN NOT NULL,
    failure_reason VARCHAR(120),
    attempted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_login_user_time ON login_attempts(username, attempted_at);

-- ====================================================================
-- SEED DATA (Idempotent MERGE preserving existing records)
-- ====================================================================

MERGE INTO users (user_id, username, password_hash, role, email, account_status, risk_classification) KEY(username) VALUES
(1, 'admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN', 'admin@fraudshield.enterprise.com', 'ACTIVE', 'LOW'),
(2, 'john_doe', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'USER', 'john.doe@example.com', 'ACTIVE', 'LOW'),
(3, 'alice_smith', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'USER', 'alice.smith@example.com', 'ACTIVE', 'LOW');

MERGE INTO system_configs (config_key, config_value, updated_by) KEY(config_key) VALUES
('monitor_threshold', '0.30', 'ADMIN'),
('flag_threshold', '0.70', 'ADMIN'),
('block_threshold', '0.90', 'ADMIN'),
('velocity_time_window_minutes', '10', 'ADMIN'),
('velocity_max_count', '3', 'ADMIN'),
('velocity_1m_max', '2', 'ADMIN'),
('velocity_5m_max', '4', 'ADMIN'),
('velocity_1h_max', '10', 'ADMIN'),
('high_amount_threshold', '5000.00', 'ADMIN'),
('active_engine', 'HYBRID', 'ADMIN'),
('ml_weight_amount', '0.30', 'ADMIN'),
('ml_weight_location', '0.25', 'ADMIN'),
('ml_weight_device', '0.20', 'ADMIN'),
('ml_weight_velocity', '0.25', 'ADMIN'),
('max_login_attempts', '5', 'ADMIN'),
('lockout_minutes', '15', 'ADMIN');

-- Default Configurable Fraud Detection Rules
MERGE INTO fraud_detection_rules (rule_code, rule_name, description, rule_type, threshold_value, risk_weight, priority, is_enabled, updated_by) KEY(rule_code) VALUES
('RULE_HIGH_AMOUNT_WIRE', 'High-Value Transaction Escalation', 'Flags transactions exceeding configurable high-amount limit.', 'AMOUNT', 5000.00, 0.35, 1, TRUE, 'SYSTEM'),
('RULE_CRITICAL_WIRE_CAP', 'Critical Wire Transfer Cap', 'Strongly escalates wire transfers above institutional limit.', 'AMOUNT', 25000.00, 0.55, 1, TRUE, 'SYSTEM'),
('RULE_HIGH_RISK_GEO', 'High-Risk Jurisdiction Alert', 'Flags payments originating from designated elevated-risk regions.', 'LOCATION', 1.0, 0.35, 2, TRUE, 'SYSTEM'),
('RULE_VELOCITY_BURST', 'Rapid Transaction Burst Window', 'Detects repeated automated payment attempts in a short window.', 'VELOCITY', 3.0, 0.40, 2, TRUE, 'SYSTEM'),
('RULE_UNKNOWN_DEVICE', 'Unrecognized Device Fingerprint', 'Escalates payments initiated from unseen or revoked devices.', 'DEVICE', 1.0, 0.30, 3, TRUE, 'SYSTEM'),
('RULE_CVV_FAILURE', 'Card CVV Verification Mismatch', 'Applies risk penalty when issuer CVV verification fails.', 'PATTERN', 1.0, 0.30, 3, TRUE, 'SYSTEM');

-- Baseline Behavioral Profile & Trusted Device for Demo User john_doe (user_id=2)
MERGE INTO user_behavior_profiles (user_id, tx_count, avg_amount, m2_amount, std_dev_amount, max_amount, common_locations, common_devices, preferred_tx_type, common_hours, last_location) KEY(user_id) VALUES
(2, 5, 165.00, 18000.0, 67.08, 450.00, 'New York, US|Chicago, US', 'dev-fp-john-laptop', 'CREDIT_CARD', '09,10,11,14,15,18', 'New York, US');

MERGE INTO trusted_devices (user_id, device_fingerprint, browser_info, ip_address, is_trusted) KEY(user_id, device_fingerprint) VALUES
(2, 'dev-fp-john-laptop', 'Chrome / Enterprise Desktop', '192.168.1.10', TRUE);

-- Sample Initial Transactions
MERGE INTO transactions (transaction_id, user_id, amount, currency, transaction_type, location, ip_address, device_fingerprint, browser_info, category, timestamp, risk_score, status, card_number_last4, card_network, cvv_verified, billing_zip, evaluation_notes, decision_engine) KEY(transaction_id) VALUES
('TX-CC-9801', 2, 85.50, 'USD', 'CREDIT_CARD', 'New York, US', '192.168.1.10', 'dev-fp-john-laptop', 'Chrome 122 / Desktop', 'RETAIL', DATEADD('DAY', -3, CURRENT_TIMESTAMP), 0.12, 'APPROVED', '4242', 'VISA', TRUE, '10001', 'Standard domestic transaction, matched behavioral profile', 'ML_ANOMALY'),
('TX-CC-9802', 2, 450.00, 'USD', 'CREDIT_CARD', 'New York, US', '192.168.1.10', 'dev-fp-john-laptop', 'Chrome 122 / Desktop', 'ELECTRONICS', DATEADD('DAY', -1, CURRENT_TIMESTAMP), 0.28, 'APPROVED', '4242', 'VISA', TRUE, '10001', 'Within baseline purchase limits', 'RULE_BASED'),
('TX-WT-9803', 2, 12500.00, 'USD', 'WIRE_TRANSFER', 'Lagos, NG', '102.89.23.44', 'dev-fp-unknown-778', 'Unknown Automated Client', 'BUSINESS', DATEADD('HOUR', -6, CURRENT_TIMESTAMP), 0.95, 'BLOCKED', NULL, NULL, NULL, NULL, 'BLOCKED: High wire transfer amount to high-risk jurisdiction from unrecognized device', 'ML_ANOMALY');

MERGE INTO fraud_alerts (alert_id, transaction_id, user_id, alert_reason, severity, is_read) KEY(alert_id) VALUES
(1, 'TX-WT-9803', 2, 'CRITICAL: Wire transfer $12,500.00 to Lagos, NG from unrecognized IP/device exceeded block threshold (Score: 0.95)', 'CRITICAL', FALSE);

MERGE INTO investigation_cases (case_id, transaction_id, user_id, assigned_admin, case_status, priority, resolution_summary) KEY(transaction_id) VALUES
(1, 'TX-WT-9803', 2, 'admin', 'OPEN', 'CRITICAL', 'Auto-escalated high-value cross-border wire from unrecognized device');

MERGE INTO security_notifications (notification_id, user_id, transaction_id, notification_type, title, message, severity, is_read) KEY(notification_id) VALUES
(1, 2, 'TX-WT-9803', 'TX_BLOCKED', 'Blocked Wire Transfer Alert', 'A $12,500.00 wire transfer from Lagos, NG on an unrecognized device was blocked for your protection.', 'CRITICAL', FALSE);
