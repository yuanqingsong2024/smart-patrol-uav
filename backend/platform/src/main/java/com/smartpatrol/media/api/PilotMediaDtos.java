package com.smartpatrol.media.api;

import java.time.Instant;
import java.util.List;

public class PilotMediaDtos {
    public record FastUploadRequest(
        String fileName,
        Long size,
        String checksum,
        String fingerprint,
        String projectId,
        String mediaType
    ) {}

    public record FastUploadResponse(
        String fingerprint,
        boolean exists,
        Long mediaId,
        String bucket,
        String objectKey,
        Long size,
        String checksum
    ) {}

    public record FingerprintResponse(
        String fingerprint,
        boolean exists,
        Long mediaId,
        String objectKey
    ) {}

    public record MediaCredentialRequest(
        String fileName,
        Long size,
        String contentType,
        String mediaType,
        String projectId,
        Long taskId,
        String requestId,
        boolean ensureUniqueName
    ) {}

    public record MediaUploadResultRequest(
        String uploadId,
        String requestId,
        String bucket,
        String objectKey,
        String fileName,
        Long size,
        String checksum,
        String contentType,
        String status,
        Long timestamp,
        String nonce,
        String signature,
        String fingerprint,
        String mediaType,
        String projectId,
        Long taskId
    ) {}

    public record MediaUploadResultResponse(
        Long mediaId,
        String status,
        String message
    ) {}

    public record GroupUploadCallbackRequest(
        List<MediaUploadResultRequest> items
    ) {}

    public record GroupUploadCallbackResponse(
        int total,
        int success,
        int failed
    ) {}

    public record WaypointListResponse(
        Long id,
        String name,
        String status,
        String projectId,
        Long taskId,
        Long mediaId,
        String bucket,
        String objectKey,
        Long size,
        String checksum,
        Boolean favorite,
        Instant uploadedAt,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record WaypointCredentialRequest(
        String fileName,
        Long size,
        String contentType,
        String projectId,
        Long taskId,
        String requestId,
        boolean ensureUniqueName
    ) {}

    public record WaypointDownloadResponse(
        Long id,
        String url,
        Instant expiresAt
    ) {}

    public record WaypointDuplicateResponse(
        boolean duplicate,
        Long existingId
    ) {}

    public record WaypointCollectRequest(
        List<Long> ids,
        boolean favorite
    ) {}

    public record WaypointCollectResponse(
        int updated,
        boolean favorite
    ) {}
}
