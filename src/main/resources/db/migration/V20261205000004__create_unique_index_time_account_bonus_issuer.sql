CREATE UNIQUE INDEX IF NOT EXISTS ux_time_account_bonus_issuer
    ON time_account (owner_type) WHERE owner_type = 'BONUS_ISSUER';
