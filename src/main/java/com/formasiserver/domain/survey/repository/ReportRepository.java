package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsBySurveyResponse_Id(long responseId);
}
