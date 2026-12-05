package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.Report;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsBySurveyResponse_Id(long responseId);

    List<Report> findAllBySurveyResponse_Survey_Id(long surveyId);

    Optional<Report> findBySurveyResponse_Id(long responseId);
}
