package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.Survey;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SurveyRepository extends JpaRepository<Survey, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Survey> findForUpdateById(long id);
}
