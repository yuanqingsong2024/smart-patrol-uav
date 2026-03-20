package com.smartpatrol.media.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.media.api.MediaDtos;
import com.smartpatrol.media.domain.MediaAsset;
import com.smartpatrol.media.domain.MediaStatus;
import com.smartpatrol.media.domain.MediaUploadSession;
import com.smartpatrol.media.domain.MediaUploadStatus;
import com.smartpatrol.media.infrastructure.MediaAssetMapper;
import com.smartpatrol.media.infrastructure.MediaUploadSessionMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaService {
    private static final long DEFAULT_CREDENTIAL_EXPIRE_SECONDS = 900L;
    private static final long DEFAULT_PREVIEW_EXPIRE_SECONDS = 600L;
    private static final long DEFAULT_CALLBACK_SKEW_SECONDS = 300L;

    private final MediaAssetMapper assetMapper;
    private final MediaUploadSessionMapper sessionMapper;
    private final MediaStorageService storageService;
    private final String callbackSecret;
    private final String previewSecret;
    private final long credentialExpireSeconds;
    private final long previewExpireSeconds;
    private final long callbackSkewSeconds;

    public MediaService(
        MediaAssetMapper assetMapper,
        MediaUploadSessionMapper sessionMapper,
        MediaStorageService storageService,
        @Value("${media.callback.secret:}") String callbackSecret,
        @Value("${media.preview.secret:}") String previewSecret,
        @Value("${media.upload.expire-seconds:900}") long credentialExpireSeconds,
        @Value("${media.preview.expire-seconds:600}") long previewExpireSeconds,
        @Value("${media.callback.skew-seconds:300}") long callbackSkewSeconds
    ) {
        this.assetMapper = assetMapper;
        this.sessionMapper = sessionMapper;
        this.storageService = storageService;
        this.callbackSecret = callbackSecret == null ? "" : callbackSecret.trim();
        this.previewSecret = previewSecret == null ? "" : previewSecret.trim();
        if (this.previewSecret.isBlank()) {
            throw new IllegalStateException("media.preview.secret must be configured");
        }
        this.credentialExpireSeconds = credentialExpireSeconds <= 0 ? DEFAULT_CREDENTIAL_EXPIRE_SECONDS : credentialExpireSeconds;
        this.previewExpireSeconds = previewExpireSeconds <= 0 ? DEFAULT_PREVIEW_EXPIRE_SECONDS : previewExpireSeconds;
        this.callbackSkewSeconds = callbackSkewSeconds <= 0 ? DEFAULT_CALLBACK_SKEW_SECONDS : callbackSkewSeconds;
    }

    public MediaSummary getSummary() {
        long liveCount = assetMapper.selectCount(
            new LambdaQueryWrapper<MediaAsset>()
                .eq(MediaAsset::getStatus, MediaStatus.AVAILABLE)
                .eq(MediaAsset::getType, "LIVE")
                .isNull(MediaAsset::getDeletedAt)
        );
        long recordingCount = assetMapper.selectCount(
            new LambdaQueryWrapper<MediaAsset>()
                .eq(MediaAsset::getStatus, MediaStatus.AVAILABLE)
                .in(MediaAsset::getType, List.of("RECORDING", "VIDEO"))
                .isNull(MediaAsset::getDeletedAt)
        );
        Long totalBytes = assetMapper.selectObjs(
            new QueryWrapper<MediaAsset>()
                .select("COALESCE(SUM(size), 0)")
                .eq("status", MediaStatus.AVAILABLE.name())
                .isNull("deleted_at")
        ).stream()
            .findFirst()
            .map(this::toLongValue)
            .orElse(0L);
        return new MediaSummary(liveCount, recordingCount, totalBytes);
    }

    public List<MediaAsset> list(String type, String status, String projectId, Long taskId, boolean includeDeleted) {
        LambdaQueryWrapper<MediaAsset> wrapper = buildWrapper(type, status, projectId, taskId, includeDeleted);
        return assetMapper.selectList(wrapper);
    }

    public IPage<MediaAsset> page(
        String type,
        String status,
        String projectId,
        Long taskId,
        boolean includeDeleted,
        long page,
        long size
    ) {
        Page<MediaAsset> pager = new Page<>(page, size);
        LambdaQueryWrapper<MediaAsset> wrapper = buildWrapper(type, status, projectId, taskId, includeDeleted);
        return assetMapper.selectPage(pager, wrapper);
    }

    public MediaAsset get(Long id) {
        MediaAsset asset = assetMapper.selectById(id);
        if (asset == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Media not found", String.valueOf(id));
        }
        return asset;
    }

    @Transactional
    public MediaDtos.UploadCredentialResponse issueCredential(MediaDtos.UploadCredentialRequest request) {
        if (request == null || request.fileName() == null || request.fileName().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "fileName required", null);
        }
        if (request.size() != null && request.size() < 0) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid file size", String.valueOf(request.size()));
        }
        String requestId = trimToNull(request.requestId());
        if (requestId != null) {
            MediaUploadSession existing = sessionMapper.selectOne(
                new LambdaQueryWrapper<MediaUploadSession>()
                    .eq(MediaUploadSession::getRequestId, requestId)
                    .orderByDesc(MediaUploadSession::getCreatedAt)
                    .last("limit 1")
            );
            if (existing != null && !isExpired(existing.getExpiresAt())) {
                MediaAsset asset = existing.getMediaId() == null ? null : assetMapper.selectById(existing.getMediaId());
                if (asset != null) {
                    return buildCredentialResponse(existing, asset);
                }
            }
        }
        String safeName = storageService.sanitizeFileName(request.fileName());
        String objectKey = storageService.buildObjectKey(safeName);
        MediaAsset asset = new MediaAsset();
        asset.setName(safeName);
        asset.setType(trimToNull(request.mediaType()));
        asset.setProjectId(trimToNull(request.projectId()));
        asset.setPlanId(request.planId());
        asset.setTaskId(request.taskId());
        asset.setSource(trimToNull(request.source()));
        asset.setSize(request.size());
        asset.setContentType(trimToNull(request.contentType()));
        asset.setBucket(storageService.getBucket());
        asset.setObjectKey(objectKey);
        asset.setStatus(MediaStatus.UPLOADING);
        assetMapper.insert(asset);

        Instant expiresAt = Instant.now().plusSeconds(credentialExpireSeconds);
        String uploadId = UUID.randomUUID().toString().replace("-", "");
        String signature = signPayload(callbackSecret, buildUploadPayload(uploadId, objectKey, expiresAt));
        MediaUploadSession session = new MediaUploadSession();
        session.setUploadId(uploadId);
        session.setRequestId(requestId);
        session.setMediaId(asset.getId());
        session.setBucket(storageService.getBucket());
        session.setObjectKey(objectKey);
        session.setExpiresAt(expiresAt);
        session.setStatus(MediaUploadStatus.ISSUED);
        session.setSignature(signature);
        sessionMapper.insert(session);
        return buildCredentialResponse(session, asset);
    }

    @Transactional
    public MediaDtos.UploadResultResponse upload(String uploadId, String signature, Long timestamp, MultipartFile file) {
        if (uploadId == null || uploadId.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "uploadId required", null);
        }
        MediaUploadSession session = sessionMapper.selectOne(
            new LambdaQueryWrapper<MediaUploadSession>().eq(MediaUploadSession::getUploadId, uploadId)
        );
        if (session == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Upload session not found", uploadId);
        }
        if (isExpired(session.getExpiresAt())) {
            session.setStatus(MediaUploadStatus.EXPIRED);
            sessionMapper.updateById(session);
            throw new ApiException(ErrorCode.INVALID_STATE, "Upload session expired", uploadId);
        }
        if (session.getSignature() != null && !session.getSignature().isBlank()) {
            if (signature == null || !session.getSignature().equals(signature)) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid upload signature", uploadId);
            }
        }
        MediaAsset asset = session.getMediaId() == null ? null : assetMapper.selectById(session.getMediaId());
        if (asset == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Media asset not found", String.valueOf(session.getMediaId()));
        }
        storageService.store(file, asset.getObjectKey());
        if (asset.getSize() == null && file != null) {
            asset.setSize(file.getSize());
        }
        if (asset.getContentType() == null && file != null) {
            asset.setContentType(trimToNull(file.getContentType()));
        }
        assetMapper.updateById(asset);
        session.setStatus(MediaUploadStatus.UPLOADED);
        sessionMapper.updateById(session);
        Instant uploadedAt = Instant.now();
        return new MediaDtos.UploadResultResponse(asset.getId(), uploadId, asset.getObjectKey(), "UPLOADED", uploadedAt);
    }

    @Transactional
    public MediaDtos.UploadCallbackResponse callback(MediaDtos.UploadCallbackRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Callback payload required", null);
        }
        String uploadId = trimToNull(request.uploadId());
        String objectKey = trimToNull(request.objectKey());
        String requestId = trimToNull(request.requestId());
        if (uploadId == null && objectKey == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "uploadId or objectKey required", null);
        }

        MediaUploadSession session = resolveSession(uploadId, requestId, objectKey);
        if (objectKey == null && session != null) {
            objectKey = trimToNull(session.getObjectKey());
        }
        validateCallbackSignature(request, uploadId, objectKey);
        MediaAsset asset = resolveAsset(session, objectKey);
        String bucket = trimToNull(request.bucket());
        if (bucket == null && session != null) {
            bucket = trimToNull(session.getBucket());
        }
        if (asset == null) {
            if (objectKey == null) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "objectKey required", null);
            }
            asset = new MediaAsset();
            asset.setName(storageService.sanitizeFileName(request.fileName()));
            asset.setObjectKey(objectKey);
            asset.setBucket(bucket);
            asset.setSize(request.size());
            asset.setContentType(trimToNull(request.contentType()));
            asset.setChecksum(trimToNull(request.checksum()));
            asset.setStatus(MediaStatus.UPLOADING);
            assetMapper.insert(asset);
        }

        if (asset.getStatus() == MediaStatus.DELETED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Media already deleted", String.valueOf(asset.getId()));
        }

        boolean success = isSuccessStatus(request.status());
        MediaStatus target = success ? MediaStatus.AVAILABLE : MediaStatus.FAILED;
        if (asset.getStatus() != target) {
            asset.setStatus(target);
        }
        if (request.fileName() != null && !request.fileName().isBlank()) {
            asset.setName(storageService.sanitizeFileName(request.fileName()));
        }
        if (request.size() != null) {
            asset.setSize(request.size());
        }
        if (request.contentType() != null && !request.contentType().isBlank()) {
            asset.setContentType(trimToNull(request.contentType()));
        }
        if (request.checksum() != null && !request.checksum().isBlank()) {
            asset.setChecksum(trimToNull(request.checksum()));
        }
        if (bucket != null) {
            asset.setBucket(bucket);
        }
        assetMapper.updateById(asset);

        if (session != null) {
            session.setStatus(success ? MediaUploadStatus.COMPLETED : MediaUploadStatus.FAILED);
            session.setCallbackAt(Instant.now());
            sessionMapper.updateById(session);
        }
        String message = success ? "OK" : "FAILED";
        return new MediaDtos.UploadCallbackResponse(asset.getId(), target.name(), message, Instant.now());
    }

    public MediaDtos.MediaPreviewResponse preview(Long id) {
        MediaAsset asset = get(id);
        ensureAvailable(asset);
        Instant expiresAt = Instant.now().plusSeconds(previewExpireSeconds);
        String token = signPayload(previewSecret, buildPreviewPayload(asset, expiresAt));
        String baseUrl = storageService.buildPreviewBaseUrl();
        String url;
        if ("/api/media/preview".equals(baseUrl)) {
            url = baseUrl + "?id=" + asset.getId() + "&expires=" + expiresAt.getEpochSecond();
            if (token != null) {
                url += "&token=" + token;
            }
        } else {
            String separator = baseUrl.contains("?") ? "&" : "?";
            url = baseUrl + separator + "objectKey=" + asset.getObjectKey() + "&expires=" + expiresAt.getEpochSecond();
            if (token != null) {
                url += "&token=" + token;
            }
        }
        return new MediaDtos.MediaPreviewResponse(asset.getId(), url, expiresAt);
    }

    public MediaFile loadPreviewFile(Long id, Long expires, String token) {
        MediaAsset asset = get(id);
        ensureAvailable(asset);
        validatePreviewToken(asset, expires, token);
        try {
            var path = storageService.resolvePath(asset.getObjectKey());
            if (!Files.exists(path)) {
                throw new ApiException(ErrorCode.NOT_FOUND, "Media object not found", asset.getObjectKey());
            }
            Resource resource = new PathResource(path);
            Long size = asset.getSize();
            if (size == null) {
                size = Files.size(path);
            }
            return new MediaFile(resource, asset.getContentType(), size, asset.getName());
        } catch (Exception ex) {
            if (ex instanceof ApiException) {
                throw (ApiException) ex;
            }
            throw new ApiException(ErrorCode.UNKNOWN, "Failed to load media", ex.getMessage());
        }
    }

    @Transactional
    public MediaDtos.MediaDeleteResponse delete(Long id, boolean purge) {
        MediaAsset asset = get(id);
        if (asset.getStatus() == MediaStatus.DELETED) {
            return new MediaDtos.MediaDeleteResponse(asset.getId(), MediaStatus.DELETED.name(), false, asset.getDeletedAt(), asset.getPurgedAt());
        }
        asset.setStatus(MediaStatus.DELETED);
        asset.setDeletedAt(Instant.now());
        boolean purged = false;
        if (purge && asset.getObjectKey() != null) {
            purged = storageService.delete(asset.getObjectKey());
            if (purged) {
                asset.setPurgedAt(Instant.now());
            }
        }
        assetMapper.updateById(asset);
        return new MediaDtos.MediaDeleteResponse(asset.getId(), asset.getStatus().name(), purged, asset.getDeletedAt(), asset.getPurgedAt());
    }

    private LambdaQueryWrapper<MediaAsset> buildWrapper(
        String type,
        String status,
        String projectId,
        Long taskId,
        boolean includeDeleted
    ) {
        LambdaQueryWrapper<MediaAsset> wrapper = new LambdaQueryWrapper<>();
        if (type != null && !type.isBlank()) {
            wrapper.eq(MediaAsset::getType, type.trim());
        }
        if (status != null && !status.isBlank()) {
            MediaStatus resolved;
            try {
                resolved = MediaStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid media status", status);
            }
            wrapper.eq(MediaAsset::getStatus, resolved);
        } else if (!includeDeleted) {
            wrapper.ne(MediaAsset::getStatus, MediaStatus.DELETED);
        }
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq(MediaAsset::getProjectId, projectId.trim());
        }
        if (taskId != null) {
            wrapper.eq(MediaAsset::getTaskId, taskId);
        }
        wrapper.orderByDesc(MediaAsset::getCreatedAt);
        return wrapper;
    }

    private MediaUploadSession resolveSession(String uploadId, String requestId, String objectKey) {
        if (uploadId != null) {
            MediaUploadSession session = sessionMapper.selectOne(
                new LambdaQueryWrapper<MediaUploadSession>()
                    .eq(MediaUploadSession::getUploadId, uploadId)
                    .orderByDesc(MediaUploadSession::getCreatedAt)
                    .last("limit 1")
            );
            if (session != null) {
                return session;
            }
        }
        if (requestId != null) {
            MediaUploadSession session = sessionMapper.selectOne(
                new LambdaQueryWrapper<MediaUploadSession>()
                    .eq(MediaUploadSession::getRequestId, requestId)
                    .orderByDesc(MediaUploadSession::getCreatedAt)
                    .last("limit 1")
            );
            if (session != null) {
                return session;
            }
        }
        if (objectKey != null) {
            return sessionMapper.selectOne(
                new LambdaQueryWrapper<MediaUploadSession>()
                    .eq(MediaUploadSession::getObjectKey, objectKey)
                    .orderByDesc(MediaUploadSession::getCreatedAt)
                    .last("limit 1")
            );
        }
        return null;
    }

    private MediaAsset resolveAsset(MediaUploadSession session, String objectKey) {
        if (session != null && session.getMediaId() != null) {
            MediaAsset asset = assetMapper.selectById(session.getMediaId());
            if (asset != null) {
                return asset;
            }
        }
        if (objectKey == null) {
            return null;
        }
        return assetMapper.selectOne(
            new LambdaQueryWrapper<MediaAsset>()
                .eq(MediaAsset::getObjectKey, objectKey)
                .orderByDesc(MediaAsset::getCreatedAt)
                .last("limit 1")
        );
    }

    private MediaDtos.UploadCredentialResponse buildCredentialResponse(MediaUploadSession session, MediaAsset asset) {
        String uploadUrl = storageService.buildUploadUrl();
        String callbackUrl = "/api/media/upload/callback";
        Map<String, String> headers = new HashMap<>();
        if (session.getUploadId() != null) {
            headers.put("X-Upload-Id", session.getUploadId());
        }
        if (session.getSignature() != null) {
            headers.put("X-Upload-Signature", session.getSignature());
        }
        return new MediaDtos.UploadCredentialResponse(
            session.getUploadId(),
            asset.getId(),
            asset.getBucket(),
            asset.getObjectKey(),
            uploadUrl,
            "POST",
            session.getExpiresAt(),
            session.getSignature(),
            callbackUrl,
            headers
        );
    }

    private void ensureAvailable(MediaAsset asset) {
        if (asset.getStatus() != MediaStatus.AVAILABLE) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Media not available", asset.getStatus().name());
        }
        if (asset.getDeletedAt() != null) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Media deleted", String.valueOf(asset.getId()));
        }
    }

    private boolean isExpired(Instant expiresAt) {
        return expiresAt != null && expiresAt.isBefore(Instant.now());
    }

    private void validateCallbackSignature(MediaDtos.UploadCallbackRequest request, String uploadId, String objectKey) {
        if (callbackSecret.isBlank()) {
            return;
        }
        Long timestamp = request.timestamp();
        String nonce = trimToNull(request.nonce());
        String signature = trimToNull(request.signature());
        if (timestamp == null || nonce == null || signature == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "callback signature required", null);
        }
        long now = Instant.now().getEpochSecond();
        if (Math.abs(now - timestamp) > callbackSkewSeconds) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "callback timestamp expired", String.valueOf(timestamp));
        }
        String payload = buildCallbackPayload(uploadId, objectKey, timestamp, nonce);
        String expected = signPayload(callbackSecret, payload);
        if (expected != null && !expected.equals(signature)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid callback signature", null);
        }
    }

    private void validatePreviewToken(MediaAsset asset, Long expires, String token) {
        if (expires == null || token == null || token.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Preview token required", null);
        }
        long now = Instant.now().getEpochSecond();
        if (expires < now) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Preview token expired", String.valueOf(expires));
        }
        String payload = buildPreviewPayload(asset, Instant.ofEpochSecond(expires));
        String expected = signPayload(previewSecret, payload);
        if (expected == null || !expected.equals(token)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid preview token", null);
        }
    }

    private boolean isSuccessStatus(String status) {
        if (status == null || status.isBlank()) {
            return true;
        }
        String value = status.trim().toUpperCase();
        return !(value.equals("FAILED") || value.equals("ERROR"));
    }

    private String buildUploadPayload(String uploadId, String objectKey, Instant expiresAt) {
        String expireValue = expiresAt == null ? "" : String.valueOf(expiresAt.getEpochSecond());
        return uploadId + ":" + objectKey + ":" + expireValue;
    }

    private String buildCallbackPayload(String uploadId, String objectKey, long timestamp, String nonce) {
        String uploadValue = uploadId == null ? "" : uploadId;
        String keyValue = objectKey == null ? "" : objectKey;
        return uploadValue + ":" + keyValue + ":" + timestamp + ":" + nonce;
    }

    private String buildPreviewPayload(MediaAsset asset, Instant expiresAt) {
        String expireValue = expiresAt == null ? "" : String.valueOf(expiresAt.getEpochSecond());
        return asset.getId() + ":" + asset.getObjectKey() + ":" + expireValue;
    }

    private String signPayload(String secret, String payload) {
        if (secret == null || secret.isBlank() || payload == null) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            return null;
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Long toLongValue(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    public record MediaFile(Resource resource, String contentType, Long size, String fileName) {}
}
