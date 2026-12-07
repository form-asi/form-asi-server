package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.SurveyTargetCondition;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SurveyTargetConditionRepository extends JpaRepository<SurveyTargetCondition, Long> {

    List<SurveyTargetCondition> findAllBySurvey_Id(long surveyId);

    List<SurveyTargetCondition> findAllBySurvey_IdIn(Collection<Long> surveyIds);
}
