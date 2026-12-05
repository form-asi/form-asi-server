package com.formasiserver.domain.survey.infra;

import static com.formasiserver.domain.survey.dto.request.SurveyScreenshotUploadRequest.MAX_SIZE_BYTES;

import com.formasiserver.domain.survey.dto.response.SurveyScreenshotUploadResponse;
import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

@Component
@RequiredArgsConstructor
public class SurveyScreenshotStorage {

    private static final Duration UPLOAD_TTL = Duration.ofMinutes(5);
    private static final Pattern OBJECT_ID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
    private static final byte[] JPEG_SIGNATURE = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};

    private final S3Presigner presigner;
    private final S3Client s3Client;
    private final SurveyScreenshotProperties properties;

    public SurveyScreenshotUploadResponse presignUpload(long surveyId, long responseId, String contentType) {
        return presignUpload(screenshotPrefix(surveyId, responseId), contentType);
    }

    public SurveyScreenshotUploadResponse presignReportEvidenceUpload(long surveyId, long responseId, String contentType) {
        return presignUpload(reportEvidencePrefix(surveyId, responseId), contentType);
    }

    private SurveyScreenshotUploadResponse presignUpload(String prefix, String contentType) {
        String bucket = requireBucket();
        String key = prefix + UUID.randomUUID();
        try {
            PresignedPutObjectRequest signed = presigner.presignPutObject(presign -> presign
                    .signatureDuration(UPLOAD_TTL)
                    .putObjectRequest(put -> put.bucket(bucket).key(key).contentType(contentType).ifNoneMatch("*")));
            Map<String, String> headers = new LinkedHashMap<>();
            signed.signedHeaders().forEach((name, values) -> {
                if (!"host".equalsIgnoreCase(name)) {
                    headers.put(name, String.join(",", values));
                }
            });
            return new SurveyScreenshotUploadResponse(signed.url().toExternalForm(), key, headers, signed.expiration());
        } catch (SdkException e) {
            throw new ApiException(ErrorCode.SCREENSHOT_STORAGE_UNAVAILABLE, e);
        }
    }

    public SignedRead presignView(String objectKey, Duration duration) {
        return presignRead(objectKey, duration, "inline");
    }

    public SignedRead presignDownload(String objectKey, Duration duration, long responseId) {
        return presignRead(objectKey, duration, "attachment; filename=\"survey-response-" + responseId + "\"");
    }

    private SignedRead presignRead(String objectKey, Duration duration, String disposition) {
        String bucket = requireBucket();
        try {
            var signed = presigner.presignGetObject(presign -> presign
                    .signatureDuration(duration)
                    .getObjectRequest(get -> get.bucket(bucket).key(objectKey)
                            .responseContentDisposition(disposition).responseCacheControl("no-store")));
            return new SignedRead(signed.url().toExternalForm(), signed.expiration());
        } catch (SdkException e) {
            throw new ApiException(ErrorCode.SCREENSHOT_STORAGE_UNAVAILABLE, e);
        }
    }

    public void validateUploadedObject(long surveyId, long responseId, String key) {
        validateUploadedObject(screenshotPrefix(surveyId, responseId), key);
    }

    public void validateReportEvidence(long surveyId, long responseId, String key) {
        validateUploadedObject(reportEvidencePrefix(surveyId, responseId), key);
    }

    private void validateUploadedObject(String prefix, String key) {
        if (key == null || !key.startsWith(prefix) || !OBJECT_ID.matcher(key.substring(prefix.length())).matches()) {
            throw new ApiException(ErrorCode.INVALID_SCREENSHOT);
        }
        String bucket = requireBucket();
        try {
            var object = s3Client.headObject(HeadObjectRequest.builder().bucket(bucket).key(key).build());
            byte[] expected = switch (object.contentType() == null ? "" : object.contentType()) {
                case "image/png" -> PNG_SIGNATURE;
                case "image/jpeg" -> JPEG_SIGNATURE;
                default -> throw new ApiException(ErrorCode.INVALID_SCREENSHOT);
            };
            if (object.contentLength() > MAX_SIZE_BYTES || object.contentLength() <= expected.length) {
                throw new ApiException(ErrorCode.INVALID_SCREENSHOT);
            }
            var request = GetObjectRequest.builder().bucket(bucket).key(key)
                    .ifMatch(object.eTag()).range("bytes=0-" + (expected.length - 1)).build();
            byte[] actual = s3Client.getObjectAsBytes(request).asByteArray();
            if (!Arrays.equals(actual, expected)) {
                throw new ApiException(ErrorCode.INVALID_SCREENSHOT);
            }
        } catch (S3Exception e) {
            if (e.statusCode() == 404 || e.statusCode() == 412) {
                throw new ApiException(ErrorCode.INVALID_SCREENSHOT, e);
            }
            throw new ApiException(ErrorCode.SCREENSHOT_STORAGE_UNAVAILABLE, e);
        } catch (SdkException e) {
            throw new ApiException(ErrorCode.SCREENSHOT_STORAGE_UNAVAILABLE, e);
        }
    }

    private String requireBucket() {
        String bucket = properties.bucket();
        if (!StringUtils.hasText(bucket)) {
            throw new ApiException(ErrorCode.SCREENSHOT_STORAGE_UNAVAILABLE);
        }
        return bucket;
    }

    private static String screenshotPrefix(long surveyId, long responseId) {
        return "survey-screenshots/" + surveyId + "/" + responseId + "/";
    }

    private static String reportEvidencePrefix(long surveyId, long responseId) {
        return "report-evidence/" + surveyId + "/" + responseId + "/";
    }

    public record SignedRead(String url, Instant expiresAt) {
    }
}
