package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.dto.request.SurveyExploreCursor;
import com.formasiserver.domain.survey.dto.request.SurveyExploreDuration;
import com.formasiserver.domain.survey.dto.request.SurveyExploreSort;
import com.formasiserver.domain.survey.entity.Survey;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public interface SurveyQueryRepository {

    List<Survey> findOpenSurveys(@Nullable SurveyExploreCursor cursor, int limit, SurveyExploreDuration duration,
            SurveyExploreSort sort, @Nullable UUID excludeConfirmedBy);
}
