INSERT INTO users (user_id, kakao_id, nickname, role, status, notification_enabled, created_at, updated_at)
VALUES (gen_random_uuid(), 'SYSTEM:BONUS_ISSUER', '틈답', 'BONUS_ISSUER', 'SUSPENDED', FALSE,
        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

CREATE UNIQUE INDEX ux_users_bonus_issuer ON users (role) WHERE role = 'BONUS_ISSUER';

-- Use the issuer flag in ownership foreign keys so changing between USER and ADMIN stays independent of ownership.
ALTER TABLE users
    ADD COLUMN is_bonus_issuer BOOLEAN GENERATED ALWAYS AS (role = 'BONUS_ISSUER') STORED,
    ADD CONSTRAINT uk_users_id_bonus_issuer UNIQUE (user_id, is_bonus_issuer),
    ADD CONSTRAINT ck_users_bonus_issuer_status CHECK (NOT is_bonus_issuer OR status = 'SUSPENDED');
