CREATE TABLE escalations (
  escalation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  passenger_user_id VARCHAR(50) NOT NULL,
  raised_by_user_id VARCHAR(50) NULL,
  pnr VARCHAR(10) NULL,
  issue_type ENUM('BOOKING_DISPUTE','REFUND_DENIAL','FRAUD_ALLEGATION','OTHER') NOT NULL,
  summary VARCHAR(500) NOT NULL,
  conversation_history LONGTEXT NULL,
  target ENUM('CUSTOMER_SUPPORT_MANAGER','DGCA_GRIEVANCE_OFFICER') NOT NULL,
  status ENUM('OPEN','IN_REVIEW','RESOLVED','REJECTED') NOT NULL DEFAULT 'OPEN',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_escalation_passenger
    FOREIGN KEY (passenger_user_id) REFERENCES users (user_id),
  CONSTRAINT fk_escalation_raised_by
    FOREIGN KEY (raised_by_user_id) REFERENCES users (user_id),
  CONSTRAINT fk_escalation_booking
    FOREIGN KEY (pnr) REFERENCES bookings (pnr)
);

CREATE INDEX idx_escalation_passenger ON escalations (passenger_user_id);
CREATE INDEX idx_escalation_status ON escalations (status);
CREATE INDEX idx_escalation_created_at ON escalations (created_at);
