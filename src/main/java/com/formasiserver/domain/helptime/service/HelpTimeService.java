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

    public int refundSurveyReserve(Survey survey, @Nullable Long responseId, int minutes, Instant now) {
        UUID ownerId = survey.getUser().getUserId();
        TimeAccount reserve = timeAccountRepository.findForUpdateBySurvey_Id(survey.getId())
                .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
        int bonus = reserve.spendSurveyReserve(minutes);
        int regular = minutes - bonus;
        boolean restoreBonus = bonus > 0 && signupBonusRepository.findByUser_UserId(ownerId)
                .map(grant -> grant.isUsableAt(now))
                .orElse(false);
        int returnedBonus = restoreBonus ? bonus : 0;

        TimeTransfer transfer = timeTransferRepository.save(TimeTransfer.forSurveyCloseRefund(survey.getId(), responseId));
        List<TimeTransaction> entries = new ArrayList<>();
        entries.add(TimeTransaction.of(reserve, transfer, -regular, -bonus));
        if (regular + returnedBonus > 0) {
            TimeAccount owner = timeAccountRepository.findForUpdateByUser_UserId(ownerId)
                    .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
            owner.earnSurveyMinutes(regular);
            owner.restoreBonusMinutes(returnedBonus);
            entries.add(TimeTransaction.of(owner, transfer, regular, returnedBonus));
        }
        if (bonus > returnedBonus) {
            TimeAccount issuer = timeAccountRepository.findForUpdateByOwnerType("BONUS_ISSUER")
                    .orElseThrow(() -> new ApiException(ErrorCode.INTERNAL_SERVER_ERROR));
            issuer.earnSurveyMinutes(bonus - returnedBonus);
            entries.add(TimeTransaction.of(issuer, transfer, bonus - returnedBonus, 0));
        }
        timeTransactionRepository.saveAll(entries);
        return regular + returnedBonus;
    }

    @Transactional
    public long reserveForSurveyRegistration(Survey survey) {
        int requiredMinutes = Math.multiplyExact(survey.getDurationMinutes(), survey.getTargetCount());
        UUID userId = survey.getUser().getUserId();
        TimeAccount userAccount = timeAccountRepository.findForUpdateByUser_UserId(userId)
                .orElseThrow(() -> insufficientHelpTimeForRegistration(requiredMinutes, 0));
        Instant now = Instant.now();
        boolean bonusActive = signupBonusRepository.findByUser_UserId(userId)
                .map(bonus -> bonus.isUsableAt(now))
                .orElse(false);

        TimeAccount reserve = userAccount.tryReserveForSurvey(survey, requiredMinutes, bonusActive)
                .orElseThrow(() -> insufficientHelpTimeForRegistration(
                        requiredMinutes, userAccount.getAvailableMinutes(bonusActive)));
        timeAccountRepository.save(reserve);
        TimeTransfer transfer = timeTransferRepository.save(TimeTransfer.forSurveyRegistration(survey.getId()));

        int regular = reserve.getBalance();
        int bonus = reserve.getBonusBalance();
        timeTransactionRepository.saveAll(List.of(
                TimeTransaction.of(userAccount, transfer, -regular, -bonus),
                TimeTransaction.of(reserve, transfer, regular, bonus)
        ));
        return userAccount.getBalanceMinutes();
    }

    private static ApiException insufficientHelpTimeForRegistration(int requiredMinutes, long availableMinutes) {
        String message = availableMinutes < 0
                ? "도움 시간이 마이너스인 동안은 설문을 올릴 수 없어요."
                : "%d분이 모자라요. 응답 수나 소요 시간을 줄여주세요.".formatted(requiredMinutes - availableMinutes);
        return ApiException.withMessage(ErrorCode.INSUFFICIENT_HELP_TIME, message);
    }
}
