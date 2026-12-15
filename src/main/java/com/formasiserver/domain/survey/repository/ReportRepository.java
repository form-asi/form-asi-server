package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.Report;
import com.formasiserver.domain.survey.entity.Report.Status;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsBySurveyResponse_Id(long responseId);

    List<Report> findAllBySurveyResponse_Survey_Id(long surveyId);

    Optional<Report> findBySurveyResponse_Id(long responseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Report> findForUpdateById(long id);

    @Query("""
            select report from Report report
            join fetch report.surveyResponse response
            join fetch response.survey survey
            join fetch survey.user reporter
            join fetch response.user respondent
            where report.status in :statuses
                and (:keyword = '' or locate(lower(:keyword), lower(survey.title)) > 0
                    or locate(lower(:keyword), lower(reporter.nickname)) > 0
                    or locate(lower(:keyword), lower(respondent.nickname)) > 0)
            order by report.createdAt asc, report.id asc
            """)
    Slice<Report> findForReview(@Param("statuses") List<Status> statuses, @Param("keyword") String keyword,
            Pageable pageable);
}
