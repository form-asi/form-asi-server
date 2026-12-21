CREATE UNIQUE INDEX IF NOT EXISTS ux_time_transfer_survey_response_payout ON time_transfer (response_id) WHERE type IN ('SURVEY_RESPONSE_CONFIRMED', 'SIGNUP_BONUS_GRANTED');
