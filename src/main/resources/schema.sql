CREATE TABLE customers (
    customer_id VARCHAR(10) PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

INSERT INTO customers (customer_id, name) VALUES
    ('C001', 'Kim'),
    ('C002', 'Lee'),
    ('C003', 'Park');

CREATE TABLE transfers (
    transfer_id VARCHAR(36) PRIMARY KEY,
    customer_id VARCHAR(10) NOT NULL,
    send_currency VARCHAR(10) NOT NULL,
    receive_currency VARCHAR(10) NOT NULL,
    send_amount BIGINT NOT NULL,
    fee BIGINT NOT NULL,
    total_debit BIGINT NOT NULL,
    receive_amount DECIMAL(18, 2) NOT NULL,
    recipient_name VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL,
    partner_ref VARCHAR(64) UNIQUE,
    failure_reason VARCHAR(255),
    created_at VARCHAR(40) NOT NULL,
    CONSTRAINT fk_transfers_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
);

CREATE INDEX idx_transfers_customer_created ON transfers (customer_id, created_at);

CREATE TABLE idempotency_records (
    idempotency_key VARCHAR(128) PRIMARY KEY,
    request_hash VARCHAR(64) NOT NULL,
    transfer_id VARCHAR(36) NOT NULL,
    CONSTRAINT fk_idempotency_transfer FOREIGN KEY (transfer_id) REFERENCES transfers(transfer_id)
);

CREATE TABLE callback_events (
    event_id VARCHAR(128) PRIMARY KEY,
    partner_ref VARCHAR(64) NOT NULL,
    transfer_id VARCHAR(36) NOT NULL,
    processed_at VARCHAR(40) NOT NULL,
    CONSTRAINT fk_callback_transfer FOREIGN KEY (transfer_id) REFERENCES transfers(transfer_id)
);
