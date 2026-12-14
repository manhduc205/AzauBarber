CREATE TABLE shop_owner (
    phone VARCHAR(10) PRIMARY KEY,
    password_hash VARCHAR(60) NOT NULL,
    revision BIGINT NOT NULL
);

INSERT INTO shop_owner (phone, password_hash, revision) VALUES
('0378808430', '$2a$11$aCqJJAb5BgmBY7jtwGRAjeKuMl5gmsAvVzAJvEud0DfYuHKJ.UHom', 0);

ALTER TABLE service_package ADD COLUMN max_price BIGINT;
ALTER TABLE service_package ADD COLUMN child_price BIGINT;

-- Chỉ thay bốn dòng mẫu từ V1. Các phiếu cũ giữ bản sao dịch vụ riêng.
DELETE FROM service_package WHERE id IN ('cut-basic', 'cut-relax', 'perm-style', 'color-style');

INSERT INTO service_package
(id, name, description, price, max_price, child_price, duration_minutes, sort_order, active)
VALUES
('cut-basic', 'Cắt Tóc', 'Tư vấn, cắt và tạo kiểu tóc phù hợp với khuôn mặt và phong cách cá nhân.', 50000, NULL, 40000, 20, 1, TRUE),
('perm-style', 'Uốn Tóc', 'Tư vấn kiểu uốn theo yêu cầu, uốn phồng hoặc uốn xoăn, tạo độ bồng bềnh tự nhiên và giúp tóc dễ dàng tạo kiểu.', 300000, 450000, NULL, 80, 2, TRUE),
('color-style', 'Nhuộm Tóc', 'Tư vấn màu nhuộm phù hợp với tông da và phong cách cá nhân, nhuộm màu theo yêu cầu (không bao gồm tẩy tóc).', 300000, NULL, NULL, 60, 3, TRUE),
('gray-cover', 'Nhuộm Phủ Bạc', 'Nhuộm che phủ tóc bạc, giúp mái tóc đều màu, tự nhiên và mang lại diện mạo trẻ trung hơn.', 120000, 170000, NULL, 40, 4, TRUE),
('bleach', 'Tẩy Tóc', 'Nâng sáng nền tóc, hỗ trợ lên màu chuẩn đối với các tông màu sáng và màu nhuộm thời trang.', 200000, NULL, NULL, 60, 5, TRUE),
('straighten', 'Duỗi Tóc', 'Duỗi thẳng tóc, cải thiện tình trạng tóc xoăn và xù rối, giúp mái tóc suôn mượt, gọn gàng và dễ vào nếp.', 150000, 300000, NULL, 80, 6, TRUE),
('side-press', 'Ép Side Tóc', 'Ép sát phần tóc hai bên, khắc phục tình trạng tóc chỉa, giúp mái tóc ôm sát, gọn gàng và cân đối với khuôn mặt.', 200000, NULL, NULL, 40, 7, TRUE);
