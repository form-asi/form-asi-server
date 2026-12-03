CREATE UNIQUE INDEX IF NOT EXISTS ux_time_transfer_response_payout
    ON time_transfer (response_id) WHERE type = 'SURVEY_RESPONSE_CONFIRMED';
