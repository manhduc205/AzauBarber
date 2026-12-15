CREATE TABLE regular_customer (
    phone VARCHAR(10) PRIMARY KEY
);

CREATE INDEX idx_booking_customer ON booking(status, phone, appointment_date, start_time);
