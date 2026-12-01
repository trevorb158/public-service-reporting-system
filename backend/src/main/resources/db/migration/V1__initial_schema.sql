-- V1: Initial schema for Public Service Reporting System
-- This creates the base tables for residents, authorities, reports, and status tracking.

-- V1 is for a fresh schema. Never add reset/drop statements to a versioned migration.

-- Residents: people submitting reports
CREATE TABLE resident (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  phone_number VARCHAR(20) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Authorities: generic demo routing destinations; no real agency connection
CREATE TABLE authority (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(50) NOT NULL UNIQUE,
  name VARCHAR(255) NOT NULL,
  service_category VARCHAR(100) NOT NULL,
  contact_email VARCHAR(255),
  contact_phone VARCHAR(20),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Reports: service reports submitted by residents
CREATE TABLE report (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  resident_id BIGINT NOT NULL,
  authority_id BIGINT NOT NULL,
  service_category VARCHAR(100) NOT NULL,
  title VARCHAR(255) NOT NULL,
  description TEXT NOT NULL,

  -- Location details
  latitude DECIMAL(10, 8),
  longitude DECIMAL(11, 8),
  location_source VARCHAR(50),  -- V1 uses browser_geolocation or manual_entry
  location_accuracy_m INT,
  location_confirmed_at TIMESTAMP,
  landmark VARCHAR(255),

  -- Photo
  has_photo BOOLEAN DEFAULT FALSE,
  photo_storage_key VARCHAR(255),  -- e.g., UUID-based filename

  -- Report status lifecycle
  status VARCHAR(50) DEFAULT 'submitted',  -- submitted, acknowledged, in_progress, resolved, rejected
  submitted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  assigned_at TIMESTAMP,
  resolved_at TIMESTAMP,

  -- Audit
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  FOREIGN KEY (resident_id) REFERENCES resident(id) ON DELETE CASCADE,
  FOREIGN KEY (authority_id) REFERENCES authority(id) ON DELETE RESTRICT,
  INDEX idx_resident_id (resident_id),
  INDEX idx_authority_id (authority_id),
  INDEX idx_status (status),
  INDEX idx_submitted_at (submitted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Report status history: tracks state transitions
CREATE TABLE report_status_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  report_id BIGINT NOT NULL,
  previous_status VARCHAR(50),
  new_status VARCHAR(50) NOT NULL,
  changed_by_resident_id BIGINT,
  changed_by_authority_id BIGINT,
  note TEXT,
  changed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

  FOREIGN KEY (report_id) REFERENCES report(id) ON DELETE CASCADE,
  FOREIGN KEY (changed_by_resident_id) REFERENCES resident(id) ON DELETE SET NULL,
  FOREIGN KEY (changed_by_authority_id) REFERENCES authority(id) ON DELETE SET NULL,
  INDEX idx_report_id (report_id),
  INDEX idx_changed_at (changed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed generic demo destinations for the proposed V1 categories.
INSERT INTO authority (code, name, service_category, contact_email, contact_phone) VALUES
('demo_roads', 'Demo Roads Service Desk', 'roads', NULL, NULL),
('demo_water', 'Demo Water Service Desk', 'water', NULL, NULL),
('demo_electricity', 'Demo Electricity Service Desk', 'electricity', NULL, NULL);

-- Resident accounts are created through the authentication flow, not seeded with fake password hashes.
