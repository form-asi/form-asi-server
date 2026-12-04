package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.Survey;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SurveyRepository extends JpaRepository<Survey, Long> {

    List<Survey> findAllByUser_UserIdOrderByCreatedAtDescIdDesc(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Survey> findForUpdateById(long id);
}
