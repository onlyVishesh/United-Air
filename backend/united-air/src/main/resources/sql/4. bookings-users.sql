CREATE TABLE IF NOT EXISTS users (
user_id VARCHAR(50) NOT NULL PRIMARY KEY,
username VARCHAR(100) NOT NULL UNIQUE,
password VARCHAR(255) NOT NULL,
role ENUM('PASSENGER','AIRLINE_STAFF','ADMIN') NOT NULL DEFAULT 'PASSENGER'
);

CREATE TABLE bookings (
  pnr VARCHAR(10) NOT NULL PRIMARY KEY,
  user_id VARCHAR(50) NOT NULL,
  flight_no VARCHAR(20) NOT NULL,
  flight_date DATE NOT NULL,
  seat_no VARCHAR(8) NOT NULL,
  fare DECIMAL(10,2) NOT NULL,
  status ENUM('CONFIRMED','CHECKED_IN','REFUND_REQUESTED', 'REFUND_INITIATED','REFUNDED') NOT NULL DEFAULT 'CONFIRMED',
  booked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_booking_user
    FOREIGN KEY (user_id) REFERENCES users (user_id),
  CONSTRAINT fk_booking_flight
    FOREIGN KEY (flight_no, flight_date) REFERENCES flights (flight_no, flight_date)
);

CREATE INDEX idx_bookings_status ON bookings (status);
CREATE INDEX idx_bookings_user ON bookings (user_id);
CREATE INDEX idx_bookings_seat ON bookings (seat_no);

-- Password = 'password123' (BCrypt)
INSERT INTO users (user_id, username, password, role) VALUES
('USR-000001', 'vishesh.passenger', '$2a$10$h8dM26Nh6xX6YsJhBKt3uOHQf7QfQAtF5NCz7L3A5kZZgwyU0vbz2', 'PASSENGER'),
('USR-000002', 'airline.staff', '$2a$10$h8dM26Nh6xX6YsJhBKt3uOHQf7QfQAtF5NCz7L3A5kZZgwyU0vbz2', 'AIRLINE_STAFF'),
('USR-000003', 'admin.user', '$2a$10$h8dM26Nh6xX6YsJhBKt3uOHQf7QfQAtF5NCz7L3A5kZZgwyU0vbz2', 'ADMIN');


-- Insert booking data
INSERT INTO bookings (pnr, user_id, flight_no, flight_date, seat_no, fare, status) VALUES
('PNR001', 'USR-000001', 'UA101', '2026-11-01', '1A', 500.00, 'CONFIRMED'),
('PNR002', 'USR-000001', 'UA102', '2026-11-01', '2A', 300.00, 'CONFIRMED'),
('PNR003', 'USR-000001', 'UA201', '2026-11-02', '3A', 150.00, 'CONFIRMED'),
('PNR004', 'USR-000001', 'UA202', '2026-11-02', '1B', 500.00, 'CONFIRMED'),
('PNR005', 'USR-000001', 'UA301', '2026-11-03', '2B', 300.00, 'CONFIRMED'),
('PNR006', 'USR-000002', 'UA302', '2026-11-03', '3B', 150.00, 'CONFIRMED'),
('PNR007', 'USR-000002', 'UA401', '2026-11-04', '1A', 500.00, 'CONFIRMED'),
('PNR008', 'USR-000002', 'UA402', '2026-11-04', '2A', 300.00, 'CONFIRMED'),
('PNR009', 'USR-000003', 'UA501', '2026-11-05', '3A', 150.00, 'CONFIRMED'),
('PNR010', 'USR-000003', 'UA502', '2026-11-05', '1B', 500.00, 'CONFIRMED');