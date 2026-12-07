CREATE INDEX IF NOT EXISTS ix_survey_status_created_at_id ON survey (status, created_at DESC, id DESC);
