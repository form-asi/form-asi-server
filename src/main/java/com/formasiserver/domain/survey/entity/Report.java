package com.formasiserver.domain.survey.entity;

import com.formasiserver.global.entity.BaseTimeEntity;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "report")
public class Report extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "survey_response_id", nullable = false)
    private SurveyResponse surveyResponse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReportReason reason;

    @Column(name = "reason_other", nullable = true, length = 250)
    private String reasonOther;

    @Column(nullable = true, length = 250)
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "processed_by", nullable = true)
    private UUID processedBy;

    @OneToMany(mappedBy = "report", cascade = CascadeType.PERSIST)
    private List<ReportEvidence> evidence = new ArrayList<>();

    public static Report submit(SurveyResponse response, ReportReason reason, @Nullable String reasonOther,
            @Nullable String details, List<String> evidenceKeys) {
        Report report = new Report();
        report.surveyResponse = response;
        report.reason = reason;
        report.reasonOther = reasonOther;
        report.details = details;
        report.status = Status.PENDING_REVIEW;
        evidenceKeys.forEach(key -> report.evidence.add(new ReportEvidence(report, key)));
        return report;
    }

    public enum Status {
        PENDING_REVIEW
    }
}
