package com.formasiserver.global.config;

import com.formasiserver.domain.survey.infra.SurveyScreenshotProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
public class S3Config {

    @Bean
    S3Presigner s3Presigner(SurveyScreenshotProperties properties) {
        String region = properties.region();
        return StringUtils.hasText(region)
                ? S3Presigner.builder().region(Region.of(region)).build()
                : S3Presigner.create();
    }

    @Bean
    S3Client s3Client(SurveyScreenshotProperties properties) {
        String region = properties.region();
        return StringUtils.hasText(region)
                ? S3Client.builder().region(Region.of(region)).build()
                : S3Client.create();
    }
}
