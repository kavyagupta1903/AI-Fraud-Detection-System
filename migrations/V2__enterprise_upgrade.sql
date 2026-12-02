-- ====================================================================
-- FRAUDGUARD AI - Incremental Schema Migration V2
-- Safely upgrades an existing V1 database without dropping tables or losing data.
-- Compatible with H2 / MySQL 8+ / PostgreSQL (adjust IF NOT EXISTS for strict MySQL 5.7)
-- ====================================================================

ALTER TABLE users ADD COLUMN IF NOT EXISTS account_status VARCHAR(20) DEFAULT 'ACTIVE';
ALTER TABLE users ADD COLUMN IF NOT EXISTS risk_classification VARCHAR(20) DEFAULT 'LOW';
ALTER TABLE users ADD COLUMN IF NOT EXISTS failed_login_attempts INT DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_login_at TIMESTAMP NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_login_ip VARCHAR(45);

ALTER TABLE transactions ADD COLUMN IF NOT EXISTS browser_info VARCHAR(150);

CREATE INDEX IF NOT EXISTS idx_trans_device ON transactions(device_fingerprint);
CREATE INDEX IF NOT EXISTS idx_trans_location ON transactions(location);
CREATE INDEX IF NOT EXISTS idx_audit_action ON audit_logs(action_type);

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

CREATE TABLE IF NOT EXISTS investigation_notes (
    note_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id BIGINT NOT NULL,
    author VARCHAR(50) NOT NULL,
    note_text TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_note_case FOREIGN KEY (case_id) REFERENCES investigation_cases(case_id) ON DELETE CASCADE
);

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

CREATE TABLE IF NOT EXISTS login_attempts (
    attempt_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    ip_address VARCHAR(45),
    user_agent VARCHAR(200),
    success BOOLEAN NOT NULL,
    failure_reason VARCHAR(120),
    attempted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
