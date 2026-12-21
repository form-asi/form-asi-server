ALTER TABLE survey
    ADD COLUMN survey_type VARCHAR(20) NOT NULL DEFAULT 'GENERAL',
    ADD COLUMN registered_by UUID REFERENCES users (user_id),
    ADD COLUMN closed_by UUID REFERENCES users (user_id),
    ADD COLUMN owner_is_bonus_issuer BOOLEAN GENERATED ALWAYS AS
        (survey_type IN ('SIGNUP_BENEFIT', 'CIRCULATION_SEED')) STORED,
    ADD CONSTRAINT fk_survey_owner_kind FOREIGN KEY (user_id, owner_is_bonus_issuer)
        REFERENCES users (user_id, is_bonus_issuer),
    ADD CONSTRAINT ck_survey_type_owner CHECK (
        (survey_type = 'GENERAL' AND registered_by IS NULL AND closed_by IS NULL)
        OR (owner_is_bonus_issuer AND registered_by IS NOT NULL)
    );
