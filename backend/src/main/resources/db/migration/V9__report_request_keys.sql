ALTER TABLE report
  ADD COLUMN request_key VARCHAR(36) NULL,
  ADD COLUMN request_fingerprint VARCHAR(64) NULL,
  ADD CONSTRAINT uq_report_resident_request UNIQUE (resident_id, request_key);
