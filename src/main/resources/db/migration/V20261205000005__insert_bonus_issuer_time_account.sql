INSERT INTO time_account (owner_type, balance, bonus_balance, created_at, updated_at)
VALUES ('BONUS_ISSUER', 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (owner_type) WHERE owner_type = 'BONUS_ISSUER' DO NOTHING;
