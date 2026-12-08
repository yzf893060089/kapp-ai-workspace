CREATE TABLE tc_trade_event_outbox (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(64) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    published_at DATETIME NULL,
    UNIQUE KEY uk_outbox_event_id (event_id),
    INDEX idx_outbox_status_created (status, created_at)
);

CREATE TABLE tc_user_intro_offer_usage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    period_type VARCHAR(32) NOT NULL,
    plan_code VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    used_at DATETIME NOT NULL,
    UNIQUE KEY uk_intro_user_period (user_id, period_type)
);
