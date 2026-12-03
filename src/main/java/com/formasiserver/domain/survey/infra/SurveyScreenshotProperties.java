package com.formasiserver.domain.survey.infra;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("survey.screenshot")
public record SurveyScreenshotProperties(String bucket, String region) {
}
