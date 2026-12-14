-- V2: Add authority staff table for role-based authentication
-- Staff accounts are provisioned privately; this migration creates the schema only.

CREATE TABLE authority_staff (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(100) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(255),
  authority_id BIGINT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  FOREIGN KEY (authority_id) REFERENCES authority(id) ON DELETE RESTRICT,
  INDEX idx_authority_id (authority_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Note: Staff accounts are not seeded here. Use a separate provisioning process.
