ALTER TABLE report ADD COLUMN IF NOT EXISTS processed_by UUID REFERENCES users (user_id);
