package com.formasiserver.domain.helptime.service;

import com.formasiserver.domain.helptime.dto.request.HelpTimeFilter;
import com.formasiserver.domain.helptime.dto.response.HelpTimeHistoryResponse;
import com.formasiserver.domain.helptime.entity.TimeAccount;
import com.formasiserver.domain.helptime.entity.TimeTransaction;
import com.formasiserver.domain.helptime.entity.TimeTransfer;
import com.formasiserver.domain.helptime.repository.SignupBonusRepository;
import com.formasiserver.domain.helptime.repository.TimeAccountRepository;
import com.formasiserver.domain.helptime.repository.TimeTransactionRepository;
import com.formasiserver.domain.helptime.repository.TimeTransferRepository;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyResponse;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HelpTimeService {

    private final TimeAccountRepository timeAccountRepository;
    private final TimeTransactionRepository timeTransactionRepository;
    private final TimeTransferRepository timeTransferRepository;
    private final SignupBonusRepository signupBonusRepository;

    @Transactional(readOnly = true)
    public HelpTimeHistoryResponse getHistory(UUID userId, HelpTimeFilter filter) {
        return timeAccountRepository.findByUser_UserId(userId)
                .map(account -> new HelpTimeHistoryResponse(account.getBalanceMinutes(),
                        timeTransactionRepository.findHistory(account.getId(), filter)))
                .orElseGet(() -> new HelpTimeHistoryResponse(0, List.of()));
    }

    @Transactional(readOnly = true)
    public long getBalanceMinutes(UUID userId) {
        return timeAccountRepository.findByUser_UserId(userId).map(TimeAccount::getBalanceMinutes).orElse(0L);
    }

    public long payForSurveyResponse(SurveyResponse response) {
        long surveyId = response.getSurvey().getId();
        TimeAccount reserve = timeAccountRepository.findForUpdateBySurvey_Id(surveyId)
                .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
        TimeAccount recipient = timeAccountRepository.findForUpdateByUser_UserId(response.getUser().getUserId())
                .orElseGet(() -> timeAccountRepository.save(TimeAccount.forUser(response.getUser())));

        int minutes = response.getPaidMinutes();
        int usedBonus = reserve.spendSurveyReserve(minutes);
        recipient.earnSurveyMinutes(minutes);
        TimeTransfer transfer = timeTransferRepository.save(TimeTransfer.forSurveyResponse(surveyId, response.getId()));
        timeTransactionRepository.saveAll(List.of(
                TimeTransaction.of(reserve, transfer, usedBonus - minutes, -usedBonus),
                TimeTransaction.of(recipient, transfer, minutes, 0)
        ));
        return recipient.getBalanceMinutes();
    }

    @Transactional
    public void reclaimSurveyResponse(SurveyResponse response) {
        Integer minutes = response.getPaidMinutes();
        if (minutes == null || minutes <= 0) {
            throw new ApiException(ErrorCode.INTERNAL_SERVER_ERROR);
        }

        Survey survey = response.getSurvey();
        UUID respondentId = response.getUser().getUserId();
        UUID reporterId = survey.getUser().getUserId();
        List<TimeAccount> accounts = timeAccountRepository.findUsersForUpdate(List.of(respondentId, reporterId), false);
        if (accounts.size() != 2) {
            throw new ApiException(ErrorCode.INTERNAL_SERVER_ERROR);
        }

        boolean respondentIsFirst = accounts.getFirst().getUser().getUserId().equals(respondentId);
        TimeAccount respondent = respondentIsFirst ? accounts.getFirst() : accounts.getLast();
        TimeAccount reporter = respondentIsFirst ? accounts.getLast() : accounts.getFirst();
        respondent.reclaimSurveyMinutes(minutes);
        reporter.earnSurveyMinutes(minutes);

        TimeTransfer transfer = timeTransferRepository.save(TimeTransfer.forReportReclaim(survey.getId(), response.getId()));
        timeTransactionRepository.saveAll(List.of(
                TimeTransaction.of(respondent, transfer, -minutes, 0),
                TimeTransaction.of(reporter, transfer, minutes, 0)
        ));
    }

    public int refundSurveyReserve(Survey survey, @Nullable Long responseId, int minutes, Instant now) {
        TimeAccount reserve = timeAccountRepository.findForUpdateBySurvey_Id(survey.getId())
                .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
        int bonus = reserve.spendSurveyReserve(minutes);
        UUID ownerId = survey.getUser().getUserId();
        int regular = minutes - bonus;
        boolean restoreBonus = bonus > 0 && isBonusUsable(ownerId, now);
        int returnedBonus = restoreBonus ? bonus : 0;
        int expiredBonus = bonus - returnedBonus;
        // 같은 트랜잭션의 후속 환불·재예치에 대비해 두 계정을 ID 순으로 잠근다.
        List<TimeAccount> refundAccounts = timeAccountRepository.findUsersForUpdate(List.of(ownerId), expiredBonus > 0);

        TimeTransfer transfer = timeTransferRepository.save(TimeTransfer.forSurveyCloseRefund(survey.getId(), responseId));
        List<TimeTransaction> entries = new ArrayList<>();
        entries.add(TimeTransaction.of(reserve, transfer, -regular, -bonus));
        if (regular + returnedBonus > 0) {
            TimeAccount owner = refundAccounts.stream()
                    .filter(account -> account.getUser().getUserId().equals(ownerId))
                    .findFirst()
                    .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
            owner.earnSurveyMinutes(regular);
            owner.restoreBonusMinutes(returnedBonus);
            entries.add(TimeTransaction.of(owner, transfer, regular, returnedBonus));
        }
        if (expiredBonus > 0) {
            TimeAccount issuer = refundAccounts.stream()
                    .filter(account -> "BONUS_ISSUER".equals(account.getOwnerType()))
                    .findFirst()
                    .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
            issuer.earnSurveyMinutes(expiredBonus);
            entries.add(TimeTransaction.of(issuer, transfer, expiredBonus, 0));
        }
        timeTransactionRepository.saveAll(entries);
        return regular + returnedBonus;
    }

    @Transactional
    public long reserveForSurveyRegistration(Survey survey) {
        int requiredMinutes = Math.multiplyExact(survey.getPayMinutes(), survey.getTargetCount());
        if (survey.isSeedSurvey()) {
            TimeAccount issuer = lockBonusIssuer();
            issuer.reclaimSurveyMinutes(requiredMinutes);
            recordSurveyReservation(issuer, TimeAccount.forSurvey(survey), requiredMinutes, 0,
                    TimeTransfer.forSurveyRegistration(survey.getId()));
            return issuer.getBalanceMinutes();
        }

        UUID userId = survey.getUser().getUserId();
        TimeAccount userAccount = timeAccountRepository.findForUpdateByUser_UserId(userId)
                .orElseThrow(() -> insufficientHelpTimeForRegistration(requiredMinutes, 0));
        boolean bonusActive = isBonusUsable(userId, Instant.now());

        int reservedBonus = userAccount.tryReserveSurveyMinutes(requiredMinutes, bonusActive)
                .orElseThrow(() -> insufficientHelpTimeForRegistration(
                        requiredMinutes, userAccount.getAvailableMinutes(bonusActive)));
        recordSurveyReservation(userAccount, TimeAccount.forSurvey(survey), requiredMinutes, reservedBonus,
                TimeTransfer.forSurveyRegistration(survey.getId()));
        return userAccount.getBalanceMinutes();
    }

    public TargetIncreaseFunding quoteTargetIncrease(Survey survey, int fundingMinutes, int expiredRefundMinutes,
            Instant now) {
        UUID ownerId = survey.getUser().getUserId();
        boolean bonusActive = isBonusUsable(ownerId, now);
        long availableMinutes = timeAccountRepository.findByUser_UserId(ownerId)
                .map(account -> account.getAvailableMinutes(bonusActive))
                .orElse(0L);
        if (survey.getStatus() == SurveyStatus.CLOSED) {
            TimeAccount reserve = timeAccountRepository.findBySurvey_Id(survey.getId())
                    .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
            if (reserve.getBalanceMinutes() < expiredRefundMinutes) {
                throw new ApiException(ErrorCode.INTERNAL_SERVER_ERROR);
            }
            long remainingReserve = reserve.getBalanceMinutes() - expiredRefundMinutes;
            int expiredBonus = bonusActive ? 0 : Math.min(expiredRefundMinutes, reserve.getBonusBalance());
            return new TargetIncreaseFunding(additionalReserveNeeded(fundingMinutes, remainingReserve),
                    availableMinutes + expiredRefundMinutes - expiredBonus);
        }
        return new TargetIncreaseFunding(fundingMinutes, availableMinutes);
    }

    public long reserveForSurveyTargetIncrease(Survey survey, int fundingMinutes, int expectedRequiredMinutes, Instant now) {
        UUID ownerId = survey.getUser().getUserId();
        TimeAccount reserve = timeAccountRepository.findForUpdateBySurvey_Id(survey.getId())
                .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
        int requiredMinutes = survey.getStatus() == SurveyStatus.CLOSED
                ? additionalReserveNeeded(fundingMinutes, reserve.getBalanceMinutes()) : fundingMinutes;
        if (requiredMinutes != expectedRequiredMinutes) {
            throw new ApiException(ErrorCode.SURVEY_RECRUITMENT_CHANGED);
        }
        TimeAccount owner = timeAccountRepository.findForUpdateByUser_UserId(ownerId)
                .orElseThrow(() -> insufficientHelpTimeForTargetIncrease(requiredMinutes, 0));
        boolean bonusActive = isBonusUsable(ownerId, now);
        int reservedBonus = owner.tryReserveSurveyMinutes(requiredMinutes, bonusActive)
                .orElseThrow(() -> insufficientHelpTimeForTargetIncrease(requiredMinutes, owner.getAvailableMinutes(bonusActive)));
        if (requiredMinutes > 0) {
            recordSurveyReservation(owner, reserve, requiredMinutes, reservedBonus,
                    TimeTransfer.forSurveyTargetIncrease(survey.getId()));
        }
        return owner.getBalanceMinutes();
    }

    private static int additionalReserveNeeded(int fundingMinutes, long currentReserveMinutes) {
        return Math.toIntExact(Math.max(0, fundingMinutes - currentReserveMinutes));
    }

    private boolean isBonusUsable(UUID ownerId, Instant now) {
        return signupBonusRepository.findByUser_UserId(ownerId).map(bonus -> bonus.isUsableAt(now)).orElse(false);
    }

    private TimeAccount lockBonusIssuer() {
        return timeAccountRepository.findForUpdateByOwnerType("BONUS_ISSUER")
                .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
    }

    private void recordSurveyReservation(TimeAccount userAccount, TimeAccount reserve, int requiredMinutes, int reservedBonus,
            TimeTransfer reservation) {
        int regular = requiredMinutes - reservedBonus;
        reserve.earnSurveyMinutes(regular);
        reserve.restoreBonusMinutes(reservedBonus);
        timeAccountRepository.save(reserve);
        TimeTransfer transfer = timeTransferRepository.save(reservation);
        timeTransactionRepository.saveAll(List.of(
                TimeTransaction.of(userAccount, transfer, -regular, -reservedBonus),
                TimeTransaction.of(reserve, transfer, regular, reservedBonus)
        ));
    }

    private static ApiException insufficientHelpTimeForRegistration(int requiredMinutes, long availableMinutes) {
        String message = availableMinutes < 0
                ? "도움 시간이 마이너스인 동안은 설문을 올릴 수 없어요."
                : "%d분이 모자라요. 응답 수나 소요 시간을 줄여주세요.".formatted(requiredMinutes - availableMinutes);
        return ApiException.withMessage(ErrorCode.INSUFFICIENT_HELP_TIME, message);
    }

    private static ApiException insufficientHelpTimeForTargetIncrease(int requiredMinutes, long availableMinutes) {
        String message = availableMinutes < 0
                ? "도움 시간이 마이너스인 동안은 인원을 추가할 수 없어요."
                : "%d분이 모자라요. 추가할 인원을 줄이거나 도움 시간을 더 모아주세요.".formatted(requiredMinutes - availableMinutes);
        return ApiException.withMessage(ErrorCode.INSUFFICIENT_HELP_TIME, message);
    }

    public record TargetIncreaseFunding(int requiredMinutes, long availableMinutes) {
    }
}
