ALTER TABLE time_transfer ADD COLUMN IF NOT EXISTS response_id BIGINT REFERENCES survey_response (id);
