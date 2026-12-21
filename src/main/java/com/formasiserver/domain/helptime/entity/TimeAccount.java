package com.formasiserver.domain.helptime.entity;

import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.user.entity.User;
import com.formasiserver.global.entity.BaseTimeEntity;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.OptionalInt;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "time_account")
public class TimeAccount extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "survey_id", unique = true)
    private Survey survey;

    @Column(name = "owner_type", nullable = false, length = 20)
    private String ownerType;

    @Column(nullable = false)
    private long balance;

    @Column(name = "bonus_balance", nullable = false)
    private int bonusBalance;

    public static TimeAccount forUser(User user) {
        TimeAccount account = new TimeAccount();
        account.ownerType = "USER";
        account.user = user;
        return account;
    }

    public static TimeAccount forSurvey(Survey survey) {
        TimeAccount account = new TimeAccount();
        account.ownerType = "SURVEY";
        account.survey = survey;
        return account;
    }

    public long getBalanceMinutes() {
        return balance + bonusBalance;
    }

    public int spendSurveyReserve(int minutes) {
        if (getBalanceMinutes() < minutes) {
            throw new ApiException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
        int usedBonus = Math.min(minutes, bonusBalance);
        bonusBalance -= usedBonus;
        balance -= minutes - usedBonus;
        return usedBonus;
    }

    public void earnSurveyMinutes(int minutes) {
        adjustBalance(minutes);
    }

    public void reclaimSurveyMinutes(int minutes) {
        adjustBalance(-(long) minutes);
    }

    private void adjustBalance(long delta) {
        long updated = Math.addExact(balance, delta);
        balance = "BONUS_ISSUER".equals(ownerType) ? updated : Math.toIntExact(updated);
    }

    public void restoreBonusMinutes(int minutes) {
        bonusBalance = Math.addExact(bonusBalance, minutes);
    }

    public int removeBonusMinutes(int minutes) {
        int removed = Math.min(minutes, Math.max(0, bonusBalance));
        bonusBalance -= removed;
        return removed;
    }

    public long getAvailableMinutes(boolean bonusActive) {
        return balance + usableBonusBalance(bonusActive);
    }

    public OptionalInt tryReserveSurveyMinutes(int requiredMinutes, boolean bonusActive) {
        if (getAvailableMinutes(bonusActive) < requiredMinutes) {
            return OptionalInt.empty();
        }

        int reservedBonus = Math.min(requiredMinutes, Math.max(0, usableBonusBalance(bonusActive)));
        int reservedRegular = requiredMinutes - reservedBonus;
        balance -= reservedRegular;
        bonusBalance -= reservedBonus;

        return OptionalInt.of(reservedBonus);
    }

    private int usableBonusBalance(boolean bonusActive) {
        return bonusActive ? bonusBalance : Math.min(0, bonusBalance);
    }
}
