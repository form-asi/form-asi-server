ALTER TABLE time_account DROP CONSTRAINT ck_time_account_owner_type;

UPDATE time_account AS account SET user_id = issuer.user_id
FROM users AS issuer
WHERE account.owner_type = 'BONUS_ISSUER' AND issuer.role = 'BONUS_ISSUER';

ALTER TABLE time_account
    ADD COLUMN owner_is_bonus_issuer BOOLEAN GENERATED ALWAYS AS (owner_type = 'BONUS_ISSUER') STORED,
    ADD CONSTRAINT fk_time_account_owner_kind FOREIGN KEY (user_id, owner_is_bonus_issuer)
        REFERENCES users (user_id, is_bonus_issuer),
    ADD CONSTRAINT ck_time_account_owner_type CHECK (
        (owner_type IN ('USER', 'BONUS_ISSUER') AND user_id IS NOT NULL AND survey_id IS NULL)
        OR (owner_type = 'SURVEY' AND user_id IS NULL AND survey_id IS NOT NULL)
    );
