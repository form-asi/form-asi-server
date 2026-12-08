package com.formasiserver.domain.survey.repository;

import static com.formasiserver.domain.survey.entity.QSurvey.survey;
import static com.formasiserver.domain.survey.entity.QSurveyResponse.surveyResponse;

import com.formasiserver.domain.survey.dto.request.SurveyExploreCursor;
import com.formasiserver.domain.survey.dto.request.SurveyExploreDuration;
import com.formasiserver.domain.survey.dto.request.SurveyExploreSort;
import com.formasiserver.domain.survey.entity.Survey;
import com.formasiserver.domain.survey.entity.SurveyResponseStatus;
import com.formasiserver.domain.survey.entity.SurveyStatus;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
public class SurveyQueryRepositoryImpl implements SurveyQueryRepository {

    private final JPAQueryFactory queryFactory;

    @Override
    public List<Survey> findOpenSurveys(@Nullable SurveyExploreCursor cursor, int limit, SurveyExploreDuration duration,
            SurveyExploreSort sort, @Nullable UUID excludeConfirmedBy) {
        BooleanExpression open = survey.status.eq(SurveyStatus.OPEN)
                .and(survey.targetCount.longValue().gt(JPAExpressions.select(surveyResponse.count())
                        .from(surveyResponse)
                        .where(surveyResponse.survey.eq(survey),
                                surveyResponse.status.eq(SurveyResponseStatus.CONFIRMED))));
        var query = queryFactory.selectFrom(survey).where(open, durationCondition(duration));
        if (excludeConfirmedBy != null) {
            query.where(JPAExpressions.selectOne().from(surveyResponse)
                    .where(surveyResponse.survey.eq(survey), surveyResponse.user.userId.eq(excludeConfirmedBy),
                            surveyResponse.status.eq(SurveyResponseStatus.CONFIRMED))
                    .notExists());
        }
        if (cursor != null) {
            query.where(afterCursor(cursor, sort));
        }
        if (sort.isDurationSort()) {
            query.orderBy(sort.isAscending() ? survey.durationMinutes.asc() : survey.durationMinutes.desc());
        }
        if (sort == SurveyExploreSort.OLDEST) {
            query.orderBy(survey.createdAt.asc(), survey.id.asc());
        } else {
            query.orderBy(survey.createdAt.desc(), survey.id.desc());
        }
        return query.limit(limit).fetch();
    }

    private static @Nullable BooleanExpression durationCondition(SurveyExploreDuration duration) {
        return switch (duration) {
            case ALL -> null;
            case UP_TO_3 -> survey.durationMinutes.loe(3);
            case UP_TO_5 -> survey.durationMinutes.loe(5);
            case UP_TO_10 -> survey.durationMinutes.loe(10);
            case UP_TO_15 -> survey.durationMinutes.loe(15);
            case AT_LEAST_15 -> survey.durationMinutes.goe(15);
        };
    }

    private static BooleanExpression afterCursor(SurveyExploreCursor cursor, SurveyExploreSort sort) {
        if (sort == SurveyExploreSort.OLDEST) {
            return survey.createdAt.gt(cursor.createdAt())
                    .or(survey.createdAt.eq(cursor.createdAt()).and(survey.id.gt(cursor.surveyId())));
        }
        BooleanExpression afterNewest = survey.createdAt.lt(cursor.createdAt())
                .or(survey.createdAt.eq(cursor.createdAt()).and(survey.id.lt(cursor.surveyId())));
        if (sort.isDurationSort()) {
            BooleanExpression afterDuration = sort.isAscending() ? survey.durationMinutes.gt(cursor.durationMinutes())
                    : survey.durationMinutes.lt(cursor.durationMinutes());
            return afterDuration.or(survey.durationMinutes.eq(cursor.durationMinutes()).and(afterNewest));
        }
        return afterNewest;
    }
}
