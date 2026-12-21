package com.formasiserver.domain.helptime.service;

import com.formasiserver.domain.helptime.repository.SignupBonusRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SignupBonusExpiryScheduler {

    private final SignupBonusRepository signupBonusRepository;
    private final HelpTimeService helpTimeService;

    @Scheduled(fixedDelayString = "${help-time.signup-bonus.expiry-interval}",
            initialDelayString = "${help-time.signup-bonus.expiry-interval}")
    public void settleExpiredBonuses() {
        Instant now = Instant.now();
        for (UUID userId : signupBonusRepository.findExpiredUserIds(now)) {
            try {
                helpTimeService.settleExpiredSignupBonus(userId, now);
            } catch (RuntimeException exception) {
                log.error("Failed to settle expired signup bonus for user {}", userId, exception);
            }
        }
    }
}
