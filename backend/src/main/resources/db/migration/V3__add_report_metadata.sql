-- V3: Add report metadata without inventing details for existing reports.
-- Stop all report writers and review backup/recovery steps before applying.
-- RANDOM_BYTES() is unsafe for statement-based replication.

ALTER TABLE report
  ADD COLUMN public_reference CHAR(32) CHARACTER SET ascii COLLATE ascii_bin NULL,
  ADD COLUMN sharing_consent_at TIMESTAMP NULL DEFAULT NULL,
  ADD COLUMN sharing_consent_policy_version VARCHAR(50) NULL,
  ADD COLUMN pilot_area_code VARCHAR(50) NULL,
  ADD COLUMN location_captured_at TIMESTAMP NULL DEFAULT NULL;

-- Explicitly retain updated_at while assigning a reference only where missing.
UPDATE report
SET public_reference = LOWER(HEX(RANDOM_BYTES(16))),
    updated_at = updated_at
WHERE public_reference IS NULL;

-- These constraints validate existing rows as they are added; duplicates or invalid values fail.
ALTER TABLE report
  MODIFY COLUMN public_reference CHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  ADD CONSTRAINT chk_report_public_reference_format CHECK (
    public_reference IS NOT NULL
    AND CHAR_LENGTH(public_reference) = 32
    AND UNHEX(public_reference) IS NOT NULL
    AND CAST(public_reference AS BINARY) = CAST(LOWER(public_reference) AS BINARY)
  ),
  ADD CONSTRAINT uq_report_public_reference UNIQUE (public_reference);

-- Keep legacy attribution unchanged. Staff deletion is restricted; retention policy needs review.
ALTER TABLE report_status_history
  ADD COLUMN changed_by_staff_id BIGINT NULL,
  ADD CONSTRAINT fk_report_status_history_staff
    FOREIGN KEY (changed_by_staff_id) REFERENCES authority_staff(id) ON DELETE RESTRICT;
