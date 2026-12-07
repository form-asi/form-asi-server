package com.formasiserver.domain.survey.dto.request;

public enum SurveyExploreSort {
    NEWEST,
    OLDEST,
    SHORTEST,
    LONGEST;

    public boolean isDurationSort() {
        return this == SHORTEST || this == LONGEST;
    }

    public boolean isAscending() {
        return this == OLDEST || this == SHORTEST;
    }
}
