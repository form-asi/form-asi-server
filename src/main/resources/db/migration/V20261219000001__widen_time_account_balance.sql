ALTER TABLE time_account
    ALTER COLUMN balance TYPE BIGINT,
    ADD CONSTRAINT ck_time_account_balance_range CHECK (
        owner_type = 'BONUS_ISSUER' OR balance BETWEEN -2147483648 AND 2147483647
    );
