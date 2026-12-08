CREATE UNIQUE INDEX IF NOT EXISTS ux_survey_hidden_user_survey ON survey_hidden (user_id, survey_id);
