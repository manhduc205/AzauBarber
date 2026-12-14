CREATE TABLE device_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(10) NOT NULL,
    device_id VARCHAR(36) NOT NULL,
    token TEXT NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    device_type VARCHAR(50) NOT NULL,
    is_active BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    UNIQUE (user_id, device_id),
    FOREIGN KEY (user_id) REFERENCES shop_owner(phone) ON DELETE CASCADE
);

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(10) NOT NULL,
    booking_id VARCHAR(36) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    UNIQUE (user_id, booking_id, type),
    FOREIGN KEY (user_id) REFERENCES shop_owner(phone) ON DELETE CASCADE,
    FOREIGN KEY (booking_id) REFERENCES booking(id) ON DELETE CASCADE
);
CREATE INDEX idx_inbox ON notifications(user_id, id);
CREATE INDEX idx_unread ON notifications(user_id, is_read);
