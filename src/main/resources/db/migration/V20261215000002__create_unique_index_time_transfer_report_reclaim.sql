CREATE UNIQUE INDEX IF NOT EXISTS ux_time_transfer_response_reclaim
    ON time_transfer (response_id) WHERE type = 'SURVEY_RESPONSE_RECLAIMED';
