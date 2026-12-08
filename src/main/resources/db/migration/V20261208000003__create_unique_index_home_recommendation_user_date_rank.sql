CREATE UNIQUE INDEX IF NOT EXISTS ux_home_recommendation_user_date_rank ON home_recommendation (user_id, rec_date, rank);
