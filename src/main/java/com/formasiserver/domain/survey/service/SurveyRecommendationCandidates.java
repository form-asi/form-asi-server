package com.formasiserver.domain.survey.service;

import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.formasiserver.domain.survey.entity.SurveyTargetCondition;
import com.formasiserver.domain.survey.repository.SurveyRepository;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository.StatusCount;
import com.formasiserver.domain.survey.repository.SurveyTargetConditionRepository;
import com.formasiserver.domain.survey.utils.SurveyTargetMatcher;
import com.formasiserver.domain.user.dto.response.UserProfileResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class SurveyRecommendationCandidates {

    private static final Comparator<Candidate> PRIORITY = Comparator
            .comparing(Candidate::answeredMySurvey, Comparator.reverseOrder())
            .thenComparing(Comparator.comparingInt(Candidate::restrictedItemCount).reversed())
            .thenComparingLong(candidate -> candidate.recruitment().confirmed())
            .thenComparing(candidate -> candidate.survey().getCreatedAt())
            .thenComparingLong(candidate -> candidate.survey().getId());

    private final SurveyRepository surveyRepository;
    private final SurveyTargetConditionRepository targetConditionRepository;
    private final SurveyResponseRepository responseRepository;

    @Transactional(readOnly = true)
    List<Candidate> findRanked(UUID userId, UserProfileResponse profile, Instant now) {
        List<Survey> surveys = surveyRepository.findOpenRecommendationSurveys(userId);
        if (surveys.isEmpty()) {
            return List.of();
        }

        List<Long> surveyIds = surveys.stream().map(Survey::getId).toList();
        Map<Long, List<SurveyTargetCondition>> conditionsBySurvey = targetConditionRepository
                .findAllBySurvey_IdIn(surveyIds).stream()
                .collect(Collectors.groupingBy(condition -> condition.getSurvey().getId()));
        Map<Long, List<StatusCount>> countsBySurvey = responseRepository.countRecruitmentForSurveys(surveyIds, now)
                .stream().collect(Collectors.groupingBy(StatusCount::getSurveyId));
        Set<Long> reciprocalSurveyIds = responseRepository.findSurveyIdsByAuthorsWhoAnswered(surveyIds, userId);

        List<Candidate> candidates = new ArrayList<>();
        for (Survey survey : surveys) {
            long surveyId = survey.getId();
            SurveyRecruitment recruitment = SurveyRecruitment.from(survey,
                    countsBySurvey.getOrDefault(surveyId, List.of()));
            if (recruitment.status() != SurveyStatus.OPEN) {
                continue;
            }

            Map<String, List<String>> restrictions = SurveyTargetMatcher.restrictedConditions(
                    conditionsBySurvey.getOrDefault(surveyId, List.of()));
            if (SurveyTargetMatcher.findMismatches(survey, restrictions, profile).isEmpty()) {
                int ageRestriction = survey.getMinAge() != null || survey.getMaxAge() != null ? 1 : 0;
                candidates.add(new Candidate(survey, recruitment, reciprocalSurveyIds.contains(surveyId),
                        restrictions.size() + ageRestriction));
            }
        }
        return candidates.stream().sorted(PRIORITY).toList();
    }

    record Candidate(Survey survey, SurveyRecruitment recruitment, boolean answeredMySurvey, int restrictedItemCount) {
    }
}
