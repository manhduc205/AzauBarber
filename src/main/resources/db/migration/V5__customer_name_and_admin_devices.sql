ALTER TABLE booking ADD COLUMN customer_name VARCHAR(60);

CREATE TABLE admin_device (
    id VARCHAR(36) PRIMARY KEY,
    phone VARCHAR(10) NOT NULL,
    revision BIGINT NOT NULL,
    public_key VARCHAR(160) NOT NULL,
    FOREIGN KEY (phone) REFERENCES shop_owner(phone) ON DELETE CASCADE
);
