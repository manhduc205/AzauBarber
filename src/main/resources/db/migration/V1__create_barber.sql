CREATE TABLE shop (
    id INT PRIMARY KEY,
    settings JSON NOT NULL,
    revision BIGINT NOT NULL
);

CREATE TABLE service_package (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NOT NULL,
    price BIGINT NOT NULL,
    duration_minutes INT NOT NULL,
    sort_order INT NOT NULL,
    active BOOLEAN NOT NULL
);

INSERT INTO service_package VALUES
('cut-basic', 'Cắt gội tạo kiểu 20 phút', 'Tư vấn form tóc, cắt thiết kế, gội sạch & sấy tạo kiểu.', 120000, 20, 1, true),
('cut-relax', 'Combo Cắt & Ráy tai thư giãn', 'Cắt tạo kiểu 20 phút kèm gội xả thảo mộc & cạo mặt.', 180000, 40, 2, true),
('perm-style', 'Uốn phồng / Ép side nam', 'Giữ nếp tự nhiên, dễ chăm sóc hàng ngày.', 290000, 80, 3, true),
('color-style', 'Nhuộm thời trang phủ bạc', 'Thuốc nhuộm dịu nhẹ, lên màu chuẩn tự nhiên.', 320000, 60, 4, true);

CREATE TABLE booking (
    id VARCHAR(36) PRIMARY KEY,
    request_key VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(10) NOT NULL,
    ip_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    appointment_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    party_size INT NOT NULL,
    services JSON NOT NULL,
    total BIGINT NOT NULL,
    status VARCHAR(15) NOT NULL
);
CREATE INDEX idx_schedule ON booking(appointment_date, status, start_time);
CREATE INDEX idx_phone_time ON booking(phone, created_at);
CREATE INDEX idx_ip_time ON booking(ip_hash, created_at);

CREATE TABLE shop_image (
    id VARCHAR(36) PRIMARY KEY,
    content_type VARCHAR(20) NOT NULL,
    content MEDIUMBLOB NOT NULL
);
