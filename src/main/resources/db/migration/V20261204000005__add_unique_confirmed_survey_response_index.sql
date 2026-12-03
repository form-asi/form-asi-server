CREATE UNIQUE INDEX IF NOT EXISTS ux_survey_response_confirmed
    ON survey_response (survey_id, user_id) WHERE status = 'CONFIRMED';
