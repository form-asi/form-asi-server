package com.formasiserver.domain.survey.entity;

import com.formasiserver.domain.user.entity.User;
import com.formasiserver.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "survey_response")
public class SurveyResponse extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "survey_id", nullable = false)
    private Survey survey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SurveyResponseStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "screenshot_key", length = 120)
    private String screenshotKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "perceived_duration", length = 20)
    private PerceivedDuration perceivedDuration;

    @Column(name = "paid_minutes")
    private Integer paidMinutes;

    @Column(name = "actual_duration_seconds")
    private Long actualDurationSeconds;

    @Column(name = "close_refund_pending", nullable = false)
    private boolean closeRefundPending;

    public static SurveyResponse start(Survey survey, User user, Instant now) {
        SurveyResponse response = new SurveyResponse();
        response.survey = survey;
        response.user = user;
        response.status = SurveyResponseStatus.IN_PROGRESS;
        response.startedAt = now;
        response.expiresAt = now.plus(Math.max(survey.getDurationMinutes() * 2L, 5), ChronoUnit.MINUTES);
        return response;
    }

    public SurveyResponseStatus statusAt(Instant now) {
        return status == SurveyResponseStatus.IN_PROGRESS && !expiresAt.isAfter(now)
                ? SurveyResponseStatus.EXPIRED : status;
    }

    public void finish(Instant now, String screenshotKey, PerceivedDuration perceivedDuration, boolean accepted) {
        this.status = accepted ? SurveyResponseStatus.CONFIRMED : SurveyResponseStatus.REJECTED;
        this.submittedAt = now;
        this.screenshotKey = screenshotKey;
        this.perceivedDuration = perceivedDuration;
        this.paidMinutes = accepted ? survey.getPayMinutes() : 0;
        this.actualDurationSeconds = Math.max(0, Duration.between(startedAt, now).toSeconds());
        if (accepted) {
            this.closeRefundPending = false;
        }
    }

    public void settleCloseRefund() {
        this.closeRefundPending = false;
    }

    public void release() {
        this.status = SurveyResponseStatus.EXPIRED;
    }
}
