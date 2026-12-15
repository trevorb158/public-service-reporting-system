CREATE TABLE announcement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  authority_id BIGINT NOT NULL,
  title VARCHAR(160) NOT NULL,
  body TEXT NOT NULL,
  published BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (authority_id) REFERENCES authority(id) ON DELETE RESTRICT,
  INDEX idx_announcement_published (published, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE announcement_photo (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  announcement_id BIGINT NOT NULL,
  storage_key VARCHAR(255) NOT NULL UNIQUE,
  content_type VARCHAR(50) NOT NULL,
  credit VARCHAR(255) NOT NULL,
  source_url VARCHAR(1000),
  license_name VARCHAR(100) NOT NULL,
  FOREIGN KEY (announcement_id) REFERENCES announcement(id) ON DELETE CASCADE,
  INDEX idx_announcement_photo (announcement_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
