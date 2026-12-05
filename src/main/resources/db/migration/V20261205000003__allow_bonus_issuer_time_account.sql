ALTER TABLE time_account
    DROP CONSTRAINT IF EXISTS ck_time_account_owner_type,
    ADD CONSTRAINT ck_time_account_owner_type CHECK (
        (owner_type = 'USER' AND user_id IS NOT NULL AND survey_id IS NULL)
        OR (owner_type = 'SURVEY' AND user_id IS NULL AND survey_id IS NOT NULL)
        OR (owner_type = 'BONUS_ISSUER' AND user_id IS NULL AND survey_id IS NULL)
    );
