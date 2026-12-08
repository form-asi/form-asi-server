package com.formasiserver.domain.survey.repository;

import com.formasiserver.domain.survey.entity.HomeRecommendation;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HomeRecommendationRepository extends JpaRepository<HomeRecommendation, Long> {

    @EntityGraph(attributePaths = "survey")
    List<HomeRecommendation> findAllByUser_UserIdAndRecDateOrderByRank(UUID userId, LocalDate recDate);
}
