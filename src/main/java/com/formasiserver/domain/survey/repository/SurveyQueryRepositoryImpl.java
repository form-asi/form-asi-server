package com.formasiserver.domain.survey.repository;

import static com.formasiserver.domain.survey.entity.QSurvey.survey;
import static com.formasiserver.domain.survey.entity.QSurveyResponse.surveyResponse;

import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
public class SurveyQueryRepositoryImpl implements SurveyQueryRepository {

    private final JPAQueryFactory queryFactory;

    @Override
    public List<Survey> findOpenSurveys(@Nullable Instant beforeCreatedAt, long beforeId, int limit) {
        BooleanExpression open = survey.status.eq(SurveyStatus.OPEN)
                .and(survey.targetCount.longValue().gt(JPAExpressions.select(surveyResponse.count())
                        .from(surveyResponse)
                        .where(surveyResponse.survey.eq(survey),
                                surveyResponse.status.eq(SurveyResponseStatus.CONFIRMED))));
        if (beforeCreatedAt != null) {
            open = open.and(survey.createdAt.lt(beforeCreatedAt)
                    .or(survey.createdAt.eq(beforeCreatedAt).and(survey.id.lt(beforeId))));
        }
        return queryFactory.selectFrom(survey)
                .where(open)
                .orderBy(survey.createdAt.desc(), survey.id.desc())
                .limit(limit)
                .fetch();
    }
}
