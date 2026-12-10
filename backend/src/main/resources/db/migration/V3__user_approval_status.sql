-- Adds explicit account approval status to distinguish pending registrations, approved users,
-- rejected registrations, and disabled accounts while preserving existing enabled accounts.
ALTER TABLE users
    ADD COLUMN status VARCHAR(20);

UPDATE users
SET status = CASE
    WHEN enabled THEN 'APPROVED'
    ELSE 'PENDING'
END;

ALTER TABLE users
    ALTER COLUMN status SET NOT NULL,
    ALTER COLUMN status SET DEFAULT 'APPROVED',
    ADD CONSTRAINT chk_users_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'DISABLED'));

CREATE INDEX idx_users_status ON users (status);
