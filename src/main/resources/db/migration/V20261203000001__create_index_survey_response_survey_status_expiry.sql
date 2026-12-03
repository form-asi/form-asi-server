CREATE INDEX IF NOT EXISTS ix_survey_response_survey_status_expiry ON survey_response (survey_id, status, expires_at);
