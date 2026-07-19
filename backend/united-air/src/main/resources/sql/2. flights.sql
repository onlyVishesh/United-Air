CREATE TABLE IF NOT EXISTS flights (
  flight_no VARCHAR(20) NOT NULL,
  flight_date DATE NOT NULL,
  origin VARCHAR(6) NOT NULL,
  destination VARCHAR(6) NOT NULL,
  departure DATETIME NOT NULL,
  arrival DATETIME NOT NULL,
  -- Aligned with Java FlightStatus enum (LANDED replaced by ARRIVED; ON_TIME/BOARDING/DIVERTED added)
  status ENUM('SCHEDULED', 'ON_TIME', 'DELAYED', 'BOARDING', 'CHECKIN_IN_PROGRESS', 'DEPARTED', 'ARRIVED', 'DIVERTED', 'CANCELLED') DEFAULT 'SCHEDULED',
  PRIMARY KEY (flight_no, flight_date)
);

CREATE INDEX idx_flights_route_time ON flights (origin, destination, departure);

INSERT INTO flights (flight_no, flight_date, origin, destination, departure, arrival, status) VALUES
('UA101', '2026-11-01', 'JFK', 'LAX', '2026-11-01 08:00:00', '2026-11-01 11:00:00', 'SCHEDULED'),
('UA102', '2026-11-01', 'LAX', 'JFK', '2026-11-01 12:00:00', '2026-11-01 20:00:00', 'CHECKIN_IN_PROGRESS'),
('UA201', '2026-11-02', 'ORD', 'MIA', '2026-11-02 09:30:00', '2026-11-02 13:30:00', 'SCHEDULED'),
('UA202', '2026-11-02', 'MIA', 'ORD', '2026-11-02 14:30:00', '2026-11-02 18:30:00', 'SCHEDULED'),
('UA301', '2026-11-03', 'DFW', 'SEA', '2026-11-03 07:45:00', '2026-11-03 10:45:00', 'SCHEDULED'),
('UA302', '2026-11-03', 'SEA', 'DFW', '2026-11-03 11:45:00', '2026-11-03 15:45:00', 'SCHEDULED'),
('UA401', '2026-11-04', 'SFO', 'DEN', '2026-11-04 11:30:00', '2026-11-04 09:30:00', 'SCHEDULED'),
('UA402', '2026-11-04', 'DEN', 'SFO', '2026-11-04 10:30:00', '2026-11-04 12:30:00', 'SCHEDULED'),
('UA501', '2026-11-05', 'ATL', 'BOS', '2026-11-05 08:15:00', '2026-11-05 11:45:00', 'SCHEDULED'),
('UA502', '2026-11-05', 'BOS', 'ATL', '2026-11-05 13:00:00', '2026-11-05 16:30:00', 'SCHEDULED');