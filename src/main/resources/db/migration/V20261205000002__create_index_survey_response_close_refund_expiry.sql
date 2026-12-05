CREATE INDEX IF NOT EXISTS ix_survey_response_close_refund_expiry
    ON survey_response (expires_at, survey_id) WHERE close_refund_pending;
