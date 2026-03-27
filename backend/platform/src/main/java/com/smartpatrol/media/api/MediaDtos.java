package com.smartpatrol.media.api;

import com.smartpatrol.media.domain.MediaAsset;
import com.smartpatrol.media.domain.MediaStatus;
import com.smartpatrol.media.domain.MediaStreamIndex;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.Map;

public class MediaDtos {
    public record UploadCredentialRequest(
        @NotBlank String fileName,
        Long size,
        String contentType,
        String mediaType,
        String projectId,
        Long planId,
        Long taskId,
        String source,
        String requestId
    ) {}

    public record UploadCredentialResponse(
        String uploadId,
        Long mediaId,
        String bucket,
        String objectKey,
        String uploadUrl,
        String method,
        Instant expiresAt,
        String signature,
        String callbackUrl,
        Map<String, String> headers
    ) {}

    public record UploadResultResponse(
        Long mediaId,
        String uploadId,
        String objectKey,
        String status,
        Instant uploadedAt
    ) {}

    public record UploadCallbackRequest(
        String uploadId,
        String requestId,
        String bucket,
        String objectKey,
        String fileName,
        Long size,
        String contentType,
        String checksum,
        String status,
        Long timestamp,
        String nonce,
        String signature
    ) {}

    public record UploadCallbackResponse(
        Long mediaId,
        String status,
        String message,
        Instant completedAt
    ) {}

    public record MediaPreviewResponse(
        Long mediaId,
        String url,
        Instant expiresAt
    ) {}

    public record MediaDeleteResponse(
        Long mediaId,
        String status,
        Boolean purged,
        Instant deletedAt,
        Instant purgedAt
    ) {}

    public record MediaResponse(
        Long id,
        String name,
        String type,
        MediaStatus status,
        String projectId,
        Long planId,
        Long taskId,
        Long size,
        String contentType,
        String bucket,
        String objectKey,
        String checksum,
        String source,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt,
        Instant purgedAt
    ) {
        public static MediaResponse from(MediaAsset asset) {
            if (asset == null) {
                return null;
            }
            return new MediaResponse(
                asset.getId(),
                asset.getName(),
                asset.getType(),
                asset.getStatus(),
                asset.getProjectId(),
                asset.getPlanId(),
                asset.getTaskId(),
                asset.getSize(),
                asset.getContentType(),
                asset.getBucket(),
                asset.getObjectKey(),
                asset.getChecksum(),
                asset.getSource(),
                asset.getCreatedAt(),
                asset.getUpdatedAt(),
                asset.getDeletedAt(),
                asset.getPurgedAt()
            );
        }
    }

    public record MediaStreamUpsertRequest(
        String streamId,
        String type,
        String name,
        String url,
        String protocol,
        String source,
        String status,
        String projectId,
        Long taskId,
        Long deviceId,
        Long mediaId,
        Instant startedAt,
        Instant endedAt,
        Instant expiresAt
    ) {}

    public record MediaStreamResponse(
        Long id,
        String streamId,
        String type,
        String name,
        String url,
        String protocol,
        String source,
        String status,
        String projectId,
        Long taskId,
        Long deviceId,
        Long mediaId,
        Instant startedAt,
        Instant endedAt,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static MediaStreamResponse from(MediaStreamIndex index) {
            if (index == null) {
                return null;
            }
            return new MediaStreamResponse(
                index.getId(),
                index.getStreamId(),
                index.getType(),
                index.getName(),
                index.getUrl(),
                index.getProtocol(),
                index.getSource(),
                index.getStatus(),
                index.getProjectId(),
                index.getTaskId(),
                index.getDeviceId(),
                index.getMediaId(),
                index.getStartedAt(),
                index.getEndedAt(),
                index.getExpiresAt(),
                index.getCreatedAt(),
                index.getUpdatedAt()
            );
        }
    }

    public record MediaStreamSignResponse(
        Long id,
        String url,
        Instant expiresAt
    ) {}
}
