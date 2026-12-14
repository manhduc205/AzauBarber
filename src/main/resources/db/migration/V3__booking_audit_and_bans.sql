CREATE TABLE booking_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    phone VARCHAR(10) NOT NULL,
    ip_hash VARCHAR(64),
    action VARCHAR(32) NOT NULL,
    detail VARCHAR(300) NOT NULL,
    appointment_date DATE,
    start_time TIME,
    warning BOOLEAN NOT NULL,
    phone_attempts INT NOT NULL,
    ip_attempts INT NOT NULL
);
CREATE INDEX idx_audit_phone ON booking_audit(phone, created_at);
CREATE INDEX idx_audit_ip ON booking_audit(ip_hash, created_at);
CREATE INDEX idx_audit_warning ON booking_audit(warning, id);

CREATE TABLE phone_ban (
    phone VARCHAR(10) PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    reason VARCHAR(250) NOT NULL
);
