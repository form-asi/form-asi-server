package com.formasiserver.domain.helptime.repository;

import com.formasiserver.domain.helptime.entity.TimeAccount;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TimeAccountRepository extends JpaRepository<TimeAccount, Long> {

    Optional<TimeAccount> findByUser_UserId(UUID userId);

    Optional<TimeAccount> findBySurvey_Id(long surveyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TimeAccount> findForUpdateByUser_UserId(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select account from TimeAccount account
            where account.user.userId in :userIds or (:includeBonusIssuer = true and account.ownerType = 'BONUS_ISSUER')
            order by account.id
            """)
    List<TimeAccount> findUsersForUpdate(@Param("userIds") List<UUID> userIds,
            @Param("includeBonusIssuer") boolean includeBonusIssuer);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TimeAccount> findForUpdateBySurvey_Id(long surveyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TimeAccount> findForUpdateByOwnerType(String ownerType);
}
