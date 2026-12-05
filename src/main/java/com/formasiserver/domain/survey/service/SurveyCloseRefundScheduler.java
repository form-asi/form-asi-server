package com.formasiserver.domain.survey.service;

import com.formasiserver.domain.survey.repository.SurveyResponseRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SurveyCloseRefundScheduler {

    private final SurveyResponseRepository responseRepository;
    private final SurveyService surveyService;

    @Scheduled(fixedDelayString = "${survey.close-refund.interval}",
            initialDelayString = "${survey.close-refund.interval}")
    public void settleExpiredSlots() {
        for (long surveyId : responseRepository.findSurveyIdsWithExpiredCloseRefunds(Instant.now())) {
            try {
                surveyService.settleExpiredCloseRefunds(surveyId);
            } catch (RuntimeException exception) {
                log.error("Failed to settle expired slots for survey {}", surveyId, exception);
            }
        }
    }
}
