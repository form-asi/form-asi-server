package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.Survey;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public interface SurveyQueryRepository {

    List<Survey> findOpenSurveys(@Nullable Instant beforeCreatedAt, long beforeId, int limit);
}
