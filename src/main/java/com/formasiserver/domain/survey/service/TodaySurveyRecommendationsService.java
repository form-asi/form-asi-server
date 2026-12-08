package com.formasiserver.domain.survey.service;

import com.formasiserver.domain.helptime.service.HelpTimeService;
import com.formasiserver.domain.survey.dto.response.TodaySurveyRecommendationsResponse;
import com.formasiserver.domain.survey.dto.response.TodaySurveyRecommendationsResponse.Card;
import com.formasiserver.domain.survey.entity.HomeRecommendation;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyHidden;
import com.formasiserver.domain.survey.repository.HomeRecommendationRepository;
import com.formasiserver.domain.survey.repository.SurveyHiddenRepository;
import com.formasiserver.domain.survey.repository.SurveyRepository;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository.EarnedMinutes;
import com.formasiserver.domain.survey.repository.SurveyResponseRepository.StatusCount;
import com.formasiserver.domain.survey.service.SurveyRecommendationCandidates.Candidate;
import com.formasiserver.domain.user.dto.response.UserProfileResponse;
import com.formasiserver.domain.user.entity.User;
import com.formasiserver.domain.user.repository.UserRepository;
import com.formasiserver.domain.user.service.UserService;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TodaySurveyRecommendationsService {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");
    private static final int RECOMMENDATION_LIMIT = 10;
    private static final int BASE_GOAL_COUNT = 3;
    private static final int GOAL_LIMIT = 5;
    private static final int TARGET_MINUTES = 15;

    private final UserRepository userRepository;
    private final UserService userService;
    private final HomeRecommendationRepository recommendationRepository;
    private final SurveyHiddenRepository hiddenRepository;
    private final SurveyRepository surveyRepository;
    private final SurveyResponseRepository responseRepository;
    private final SurveyRecommendationCandidates candidates;
    private final HelpTimeService helpTimeService;

    @Transactional
    public TodaySurveyRecommendationsResponse findToday(UUID userId) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED));
        Instant now = Instant.now();
        UserProfileResponse profile = userService.getMyProfile(userId);
        return refreshToday(user, profile, now);
    }

    @Transactional
    public TodaySurveyRecommendationsResponse hideRecommendation(UUID userId, long surveyId) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED));
        Instant now = Instant.now();
        UserProfileResponse profile = userService.getMyProfile(userId);
        if (!hiddenRepository.existsByUser_UserIdAndSurvey_Id(userId, surveyId)) {
            Survey survey = surveyRepository.findById(surveyId)
                    .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
            hiddenRepository.save(SurveyHidden.of(user, survey));
        }
        return refreshToday(user, profile, now);
    }

    private TodaySurveyRecommendationsResponse refreshToday(User user, UserProfileResponse profile, Instant now) {
        UUID userId = user.getUserId();
        LocalDate today = now.atZone(KOREA_ZONE).toLocalDate();
        List<HomeRecommendation> saved = recommendationRepository.findAllByUser_UserIdAndRecDateOrderByRank(userId,
                today);
        Map<Long, Long> earnedMinutes = responseRepository.findEarnedMinutesBySurvey(userId,
                today.atStartOfDay(KOREA_ZONE).toInstant(), today.plusDays(1).atStartOfDay(KOREA_ZONE).toInstant())
                .stream().collect(Collectors.toMap(EarnedMinutes::getSurveyId, EarnedMinutes::getMinutes));
        List<Candidate> ranked = candidates.findRanked(userId, profile, now);

        List<Card> cards = refreshRecommendations(user, today, now, saved, earnedMinutes.keySet(), ranked);
        return buildResponse(today, cards, earnedMinutes, helpTimeService.getBalanceMinutes(userId));
    }

    private List<Card> refreshRecommendations(User user, LocalDate today, Instant now, List<HomeRecommendation> saved,
            Set<Long> completedIds, List<Candidate> ranked) {
        Map<Long, Candidate> eligible = ranked.stream()
                .collect(Collectors.toMap(candidate -> candidate.survey().getId(), Function.identity()));
        Map<Long, Card> completedCards = findCompletedCards(user.getUserId(), now, saved, completedIds);
        List<Card> cards = new ArrayList<>(RECOMMENDATION_LIMIT);
        List<HomeRecommendation> removed = new ArrayList<>();
        for (HomeRecommendation recommendation : saved) {
            long surveyId = recommendation.getSurvey().getId();
            Candidate candidate = eligible.remove(surveyId);
            Card completed = completedCards.get(surveyId);
            if (completed != null) {
                cards.add(completed);
            } else if (candidate != null) {
                cards.add(toCard(candidate.survey(), candidate.recruitment(), candidate.answeredMySurvey(), false));
            } else {
                removed.add(recommendation);
            }
        }
        recommendationRepository.deleteAll(removed);

        long rank = saved.isEmpty() ? 0 : saved.getLast().getRank();
        List<HomeRecommendation> additions = new ArrayList<>();
        for (Candidate candidate : ranked) {
            if (cards.size() >= RECOMMENDATION_LIMIT) {
                break;
            }
            Survey survey = candidate.survey();
            if (eligible.containsKey(survey.getId())) {
                additions.add(HomeRecommendation.of(user, today, survey, ++rank));
                cards.add(toCard(survey, candidate.recruitment(), candidate.answeredMySurvey(), false));
            }
        }
        recommendationRepository.saveAll(additions);
        return cards;
    }

    private Map<Long, Card> findCompletedCards(UUID userId, Instant now, List<HomeRecommendation> saved,
            Set<Long> completedIds) {
        List<Survey> completed = saved.stream().map(HomeRecommendation::getSurvey)
                .filter(survey -> completedIds.contains(survey.getId())).toList();
        if (completed.isEmpty()) {
            return Map.of();
        }

        List<Long> surveyIds = completed.stream().map(Survey::getId).toList();
        Set<Long> hiddenIds = hiddenRepository.findHiddenSurveyIds(userId, surveyIds);
        Set<Long> reciprocalIds = responseRepository.findSurveyIdsByAuthorsWhoAnswered(surveyIds, userId);
        Map<Long, List<StatusCount>> counts = responseRepository.countRecruitmentForSurveys(surveyIds, now).stream()
                .collect(Collectors.groupingBy(StatusCount::getSurveyId));

        Map<Long, Card> cards = new HashMap<>();
        for (Survey survey : completed) {
            long surveyId = survey.getId();
            if (!hiddenIds.contains(surveyId)) {
                SurveyRecruitment recruitment = SurveyRecruitment.from(survey, counts.getOrDefault(surveyId, List.of()));
                cards.put(surveyId, toCard(survey, recruitment, reciprocalIds.contains(surveyId), true));
            }
        }
        return cards;
    }

    private static Card toCard(Survey survey, SurveyRecruitment recruitment, boolean reciprocal, boolean completed) {
        return new Card(survey.getId(), survey.getTitle(), survey.getTargetDescription(), survey.getDurationMinutes(),
                survey.getPayMinutes(), survey.getRewardDescription(), recruitment.status(),
                recruitment.toResponse(survey.getTargetCount()), reciprocal, completed);
    }

    private static TodaySurveyRecommendationsResponse buildResponse(LocalDate today, List<Card> cards,
            Map<Long, Long> earnedMinutes, long balance) {
        int goalCount = 0;
        int goalMinutes = 0;
        long goalEarned = 0;
        while (goalCount < Math.min(cards.size(), GOAL_LIMIT)
                && (goalCount < BASE_GOAL_COUNT || goalMinutes < TARGET_MINUTES)) {
            Card card = cards.get(goalCount++);
            goalMinutes += card.payMinutes();
            goalEarned += earnedMinutes.getOrDefault(card.surveyId(), 0L);
        }
        List<Card> goal = List.copyOf(cards.subList(0, goalCount));
        List<Card> more = cards.subList(goalCount, cards.size()).stream().filter(card -> !card.completed()).toList();
        long todayEarned = earnedMinutes.values().stream().mapToLong(Long::longValue).sum();
        return new TodaySurveyRecommendationsResponse(today, goal, more, goalMinutes, goalEarned, todayEarned, balance);
    }
}
