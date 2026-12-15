CREATE TABLE account_recovery (
    principal VARCHAR(80) NOT NULL PRIMARY KEY,
    code_hash VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL
);
