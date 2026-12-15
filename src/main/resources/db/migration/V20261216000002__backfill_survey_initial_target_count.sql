-- 최초 등록 시 보관 계정에 들어간 일반·혜택 시간으로 목표 인원을 복원한다.
WITH registration_reserves AS (
    SELECT transfer.survey_id, MIN(entry.amount::BIGINT + entry.bonus_amount) AS reserved_minutes
    FROM time_transfer transfer
    JOIN time_transaction entry ON entry.time_transfer_id = transfer.id
    JOIN time_account account ON account.id = entry.time_account_id AND account.survey_id = transfer.survey_id
    WHERE transfer.type = 'SURVEY_REGISTERED'
    GROUP BY transfer.survey_id
    HAVING COUNT(*) = 1
)
UPDATE survey
SET initial_target_count = (registration_reserves.reserved_minutes / survey.duration_minutes)::INTEGER
FROM registration_reserves
WHERE survey.id = registration_reserves.survey_id
  AND survey.initial_target_count IS NULL
  AND registration_reserves.reserved_minutes BETWEEN survey.duration_minutes
      AND survey.duration_minutes::BIGINT * survey.target_count
  AND registration_reserves.reserved_minutes % survey.duration_minutes = 0;
