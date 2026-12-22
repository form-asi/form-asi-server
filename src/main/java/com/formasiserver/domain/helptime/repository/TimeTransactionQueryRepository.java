package com.formasiserver.domain.helptime.repository;

import com.formasiserver.domain.helptime.dto.request.HelpTimeFilter;
import com.formasiserver.domain.helptime.dto.response.HelpTimeTransactionResponse;
import com.formasiserver.domain.survey.entity.SurveyType;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

public interface TimeTransactionQueryRepository {

    List<HelpTimeTransactionResponse> findHistory(long accountId, HelpTimeFilter filter);

    Slice<SystemMovement> findSystemMovements(String keyword, Pageable pageable);

    record SystemMovement(Instant createdAt, String type, @Nullable SurveyType surveyType, String systemName,
                          @Nullable String counterpartyName, boolean systemIsSender, long minutes) {
    }
}
