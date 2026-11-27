CREATE TABLE payment_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_id BIGINT UNSIGNED NOT NULL,
    payment_no VARCHAR(64) NOT NULL,
    provider VARCHAR(20) NOT NULL,
    provider_transaction_no VARCHAR(128) NULL,
    amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    prepay_payload_json JSON NULL,
    notify_payload_digest CHAR(64) NULL,
    paid_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_record_no (payment_no),
    KEY idx_payment_order_status (order_id, status),
    UNIQUE KEY uk_payment_provider_transaction (provider, provider_transaction_no),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES cake_order (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refund_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_id BIGINT UNSIGNED NOT NULL,
    refund_no VARCHAR(64) NOT NULL,
    provider_refund_no VARCHAR(128) NULL,
    refund_amount DECIMAL(10,2) NOT NULL,
    reason VARCHAR(255) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    requested_by_type VARCHAR(20) NOT NULL,
    requested_by_id BIGINT UNSIGNED NULL,
    completed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_record_no (refund_no),
    KEY idx_refund_order_status (order_id, status),
    CONSTRAINT fk_refund_order FOREIGN KEY (order_id) REFERENCES cake_order (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE custom_request (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    request_no VARCHAR(32) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    shop_id BIGINT UNSIGNED NOT NULL,
    theme VARCHAR(128) NULL,
    size_preference VARCHAR(128) NULL,
    flavor_preference VARCHAR(255) NULL,
    budget_min DECIMAL(10,2) NULL,
    budget_max DECIMAL(10,2) NULL,
    expected_date DATE NULL,
    message_text TEXT NULL,
    contact_name VARCHAR(64) NOT NULL,
    contact_phone VARCHAR(32) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_CONTACT',
    admin_note TEXT NULL,
    converted_order_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_custom_request_no (request_no),
    KEY idx_custom_request_user_status (user_id, status, created_at),
    KEY idx_custom_request_shop_status (shop_id, status, created_at),
    CONSTRAINT fk_custom_request_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_custom_request_shop FOREIGN KEY (shop_id) REFERENCES shop (id),
    CONSTRAINT fk_custom_request_order FOREIGN KEY (converted_order_id) REFERENCES cake_order (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE custom_attachment (
    custom_request_id BIGINT UNSIGNED NOT NULL,
    file_resource_id BIGINT UNSIGNED NOT NULL,
    sort_no INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (custom_request_id, file_resource_id),
    CONSTRAINT fk_custom_attachment_request FOREIGN KEY (custom_request_id) REFERENCES custom_request (id),
    CONSTRAINT fk_custom_attachment_file FOREIGN KEY (file_resource_id) REFERENCES file_resource (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE operation_log (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    operator_type VARCHAR(20) NOT NULL,
    operator_id BIGINT UNSIGNED NULL,
    module VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    business_type VARCHAR(64) NULL,
    business_id BIGINT UNSIGNED NULL,
    request_id VARCHAR(64) NULL,
    detail_json JSON NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_operation_log_business (business_type, business_id, created_at),
    KEY idx_operation_log_operator (operator_type, operator_id, created_at),
    KEY idx_operation_log_request (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE idempotency_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    scene VARCHAR(32) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    business_no VARCHAR(64) NULL,
    response_json JSON NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING',
    expires_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_idempotency_scene_key (scene, idempotency_key),
    KEY idx_idempotency_expiry (status, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
