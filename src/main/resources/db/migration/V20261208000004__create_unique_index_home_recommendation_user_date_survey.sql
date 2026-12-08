CREATE UNIQUE INDEX IF NOT EXISTS ux_home_recommendation_user_date_survey ON home_recommendation (user_id, rec_date, survey_id);
