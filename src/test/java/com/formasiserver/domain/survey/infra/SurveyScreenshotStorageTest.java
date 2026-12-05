package com.formasiserver.domain.survey.infra;

import static com.formasiserver.domain.survey.dto.request.SurveyScreenshotUploadRequest.MAX_SIZE_BYTES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

class SurveyScreenshotStorageTest {

    private static final String BUCKET = "survey-screenshots-test";
    private final S3Client s3 = mock(S3Client.class);
    private final SurveyScreenshotProperties properties = new SurveyScreenshotProperties(BUCKET, Region.AP_NORTHEAST_2.id());
    private final SurveyScreenshotStorage storage = new SurveyScreenshotStorage(mock(S3Presigner.class), s3, properties);
    private final String key = "survey-screenshots/1/2/" + UUID.randomUUID();
    private final HeadObjectRequest head = HeadObjectRequest.builder().bucket(BUCKET).key(key).build();

    @Test
    void signsContentTypeAndTheWritePreconditionForEachNewKey() {
        var credentials = AwsBasicCredentials.create(UUID.randomUUID().toString(), UUID.randomUUID().toString());
        try (var presigner = S3Presigner.builder().region(Region.AP_NORTHEAST_2)
                .credentialsProvider(StaticCredentialsProvider.create(credentials)).build()) {
            var signingStorage = new SurveyScreenshotStorage(presigner, s3, properties);
            Instant before = Instant.now();
            var upload = signingStorage.presignUpload(1, 2, "image/png");

            assertThat(upload.objectKey()).startsWith("survey-screenshots/1/2/");
            assertThat(upload.uploadUrl()).contains(upload.objectKey(), "X-Amz-Expires=300",
                    "X-Amz-SignedHeaders=content-type%3Bhost%3Bif-none-match");
            assertThat(upload.headers()).containsEntry("content-type", "image/png")
                    .containsEntry("if-none-match", "*").doesNotContainKey("host");
            assertThat(upload.expiresAt()).isBetween(before.plusSeconds(299), Instant.now().plusSeconds(301));
            assertThat(signingStorage.presignUpload(1, 2, "image/png").objectKey()).isNotEqualTo(upload.objectKey());
            var evidence = signingStorage.presignReportEvidenceUpload(1, 2, "image/png");
            assertThat(evidence.objectKey()).startsWith("report-evidence/1/2/");
            assertThat(evidence.headers()).containsEntry("if-none-match", "*");
        }
        verifyNoInteractions(s3);
    }

    @Test
    void signsInlineAndAttachmentReadsWithTheRequestedExpiry() {
        var credentials = AwsBasicCredentials.create(UUID.randomUUID().toString(), UUID.randomUUID().toString());
        try (var presigner = S3Presigner.builder().region(Region.AP_NORTHEAST_2)
                .credentialsProvider(StaticCredentialsProvider.create(credentials)).build()) {
            var signingStorage = new SurveyScreenshotStorage(presigner, s3, properties);
            var view = signingStorage.presignView(key, Duration.ofSeconds(90));
            var download = signingStorage.presignDownload(key, Duration.ofSeconds(90), 2);
            URI viewUri = URI.create(view.url());
            URI downloadUri = URI.create(download.url());
            assertThat(viewUri.getPath()).endsWith("/" + key);
            assertThat(downloadUri.getPath()).isEqualTo(viewUri.getPath());
            assertThat(viewUri.getQuery()).contains("response-content-disposition=inline",
                    "response-cache-control=no-store", "X-Amz-Expires=90");
            assertThat(downloadUri.getQuery()).contains("response-content-disposition=attachment; filename=\"survey-response-2\"",
                    "response-cache-control=no-store", "X-Amz-Expires=90");
        }
        verifyNoInteractions(s3);
    }

    @Test
    void checksActualSizeAndImageSignature() {
        var jpeg = GetObjectRequest.builder().bucket(BUCKET).key(key).ifMatch("test-etag").range("bytes=0-2").build();
        when(s3.headObject(head)).thenReturn(HeadObjectResponse.builder().contentLength(MAX_SIZE_BYTES)
                .contentType("image/jpeg").eTag("test-etag").build());
        when(s3.getObjectAsBytes(jpeg)).thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(),
                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff}));
        storage.validateUploadedObject(1, 2, key);

        when(s3.getObjectAsBytes(jpeg)).thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(),
                new byte[] {1, 2, 3}));
        assertInvalidScreenshot(1, 2);

        when(s3.headObject(head)).thenReturn(HeadObjectResponse.builder().contentLength(MAX_SIZE_BYTES + 1)
                .contentType("image/jpeg").build());
        assertInvalidScreenshot(1, 2);
    }

    @Test
    void rejectsKeysFromOtherSlotsWithoutCallingS3AndDetectsMissingObjects() {
        assertInvalidScreenshot(1, 3);
        verifyNoInteractions(s3);
        when(s3.headObject(head)).thenThrow(S3Exception.builder().statusCode(404).build());
        assertInvalidScreenshot(1, 2);
    }

    @Test
    void reportEvidenceOnlyAcceptsKeysInTheReportedResponseEvidencePath() {
        assertThatThrownBy(() -> storage.validateReportEvidence(1, 2, key))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_SCREENSHOT));
        assertThatThrownBy(() -> storage.validateReportEvidence(1, 2, "report-evidence/1/3/" + UUID.randomUUID()))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_SCREENSHOT));
        verifyNoInteractions(s3);
    }

    private void assertInvalidScreenshot(long surveyId, long responseId) {
        assertThatThrownBy(() -> storage.validateUploadedObject(surveyId, responseId, key))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_SCREENSHOT));
    }
}
