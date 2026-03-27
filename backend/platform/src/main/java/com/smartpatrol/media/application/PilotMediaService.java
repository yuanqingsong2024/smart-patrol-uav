package com.smartpatrol.media.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.media.api.MediaDtos;
import com.smartpatrol.media.api.PilotMediaDtos;
import com.smartpatrol.media.domain.MediaAsset;
import com.smartpatrol.media.domain.MediaFingerprint;
import com.smartpatrol.media.domain.WaypointFile;
import com.smartpatrol.media.infrastructure.MediaAssetMapper;
import com.smartpatrol.media.infrastructure.MediaFingerprintMapper;
import com.smartpatrol.media.infrastructure.WaypointFileMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PilotMediaService {
    private static final long DEFAULT_FINGERPRINT_CACHE_SECONDS = 600L;
    private static final long DEFAULT_WAYPOINT_EXPIRE_SECONDS = 600L;

    private final MediaService mediaService;
    private final MediaAssetMapper assetMapper;
    private final MediaFingerprintMapper fingerprintMapper;
    private final WaypointFileMapper waypointFileMapper;
    private final MediaStorageService storageService;
    private final String waypointSecret;
    private final long waypointExpireSeconds;
    private final long favoriteLimit;
    private final long retentionDays;
    private final long fingerprintCacheSeconds;
    private final Map<String, CachedFingerprint> fingerprintCache = new ConcurrentHashMap<>();

    public PilotMediaService(
        MediaService mediaService,
        MediaAssetMapper assetMapper,
        MediaFingerprintMapper fingerprintMapper,
        WaypointFileMapper waypointFileMapper,
        MediaStorageService storageService,
        @Value("${media.waypoint.secret:}") String waypointSecret,
        @Value("${media.waypoint.expire-seconds:600}") long waypointExpireSeconds,
        @Value("${media.waypoint.favorite-limit:200}") long favoriteLimit,
        @Value("${media.waypoint.retention-days:0}") long retentionDays,
        @Value("${media.fingerprint.cache-seconds:600}") long fingerprintCacheSeconds
    ) {
        this.mediaService = mediaService;
        this.assetMapper = assetMapper;
        this.fingerprintMapper = fingerprintMapper;
        this.waypointFileMapper = waypointFileMapper;
        this.storageService = storageService;
        this.waypointSecret = waypointSecret == null ? "" : waypointSecret.trim();
        this.waypointExpireSeconds = waypointExpireSeconds <= 0 ? DEFAULT_WAYPOINT_EXPIRE_SECONDS : waypointExpireSeconds;
        this.favoriteLimit = favoriteLimit < 0 ? 0 : favoriteLimit;
        this.retentionDays = retentionDays;
        this.fingerprintCacheSeconds = fingerprintCacheSeconds <= 0 ? DEFAULT_FINGERPRINT_CACHE_SECONDS : fingerprintCacheSeconds;
    }

    public PilotMediaDtos.FastUploadResponse fastUpload(PilotMediaDtos.FastUploadRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "payload required", null);
        }
        String fingerprint = resolveFingerprint(request.fileName(), request.size(), request.checksum(), request.fingerprint());
        MediaFingerprint existing = lookupFingerprint(fingerprint);
        if (existing == null) {
            return new PilotMediaDtos.FastUploadResponse(fingerprint, false, null, null, null, request.size(), request.checksum());
        }
        return new PilotMediaDtos.FastUploadResponse(
            fingerprint,
            true,
            existing.getMediaId(),
            storageService.getBucket(),
            existing.getObjectKey(),
            existing.getSize(),
            existing.getChecksum()
        );
    }

    public PilotMediaDtos.FingerprintResponse obtainFingerprint(String fileName, Long size, String checksum, String fingerprint) {
        String resolved = resolveFingerprint(fileName, size, checksum, fingerprint);
        MediaFingerprint existing = lookupFingerprint(resolved);
        return new PilotMediaDtos.FingerprintResponse(resolved, existing != null, existing == null ? null : existing.getMediaId(),
            existing == null ? null : existing.getObjectKey());
    }

    public MediaDtos.UploadCredentialResponse issueMediaCredential(PilotMediaDtos.MediaCredentialRequest request) {
        if (request == null || request.fileName() == null || request.fileName().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "fileName required", null);
        }
        String name = storageService.sanitizeFileName(request.fileName());
        if (request.ensureUniqueName() && "WAYPOINT".equalsIgnoreCase(request.mediaType())) {
            name = ensureUniqueWaypointName(name, request.projectId());
        }
        MediaDtos.UploadCredentialRequest mapped = new MediaDtos.UploadCredentialRequest(
            name,
            request.size(),
            request.contentType(),
            request.mediaType(),
            request.projectId(),
            null,
            request.taskId(),
            "PILOT",
            request.requestId()
        );
        return mediaService.issueCredential(mapped);
    }

    @Transactional
    public MediaDtos.UploadCredentialResponse issueWaypointCredential(PilotMediaDtos.WaypointCredentialRequest request) {
        if (request == null || request.fileName() == null || request.fileName().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "fileName required", null);
        }
        String name = storageService.sanitizeFileName(request.fileName());
        if (request.ensureUniqueName()) {
            name = ensureUniqueWaypointName(name, request.projectId());
        }
        MediaDtos.UploadCredentialRequest mapped = new MediaDtos.UploadCredentialRequest(
            name,
            request.size(),
            request.contentType(),
            "WAYPOINT",
            request.projectId(),
            null,
            request.taskId(),
            "PILOT",
            request.requestId()
        );
        MediaDtos.UploadCredentialResponse response = mediaService.issueCredential(mapped);
        if (response.mediaId() != null) {
            WaypointFile existing = waypointFileMapper.selectOne(
                new LambdaQueryWrapper<WaypointFile>().eq(WaypointFile::getMediaId, response.mediaId()).last("limit 1")
            );
            if (existing == null) {
                WaypointFile file = new WaypointFile();
                file.setMediaId(response.mediaId());
                file.setProjectId(trimToNull(request.projectId()));
                file.setTaskId(request.taskId());
                file.setName(name);
                file.setBucket(response.bucket());
                file.setObjectKey(response.objectKey());
                file.setSize(request.size());
                file.setStatus("UPLOADING");
                file.setFavorite(false);
                file.setSource("PILOT");
                if (retentionDays > 0) {
                    file.setExpiresAt(Instant.now().plusSeconds(retentionDays * 86400));
                }
                waypointFileMapper.insert(file);
            }
        }
        return response;
    }

    @Transactional
    public PilotMediaDtos.MediaUploadResultResponse reportUploadResult(PilotMediaDtos.MediaUploadResultRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "payload required", null);
        }
        MediaDtos.UploadCallbackRequest callback = new MediaDtos.UploadCallbackRequest(
            request.uploadId(),
            request.requestId(),
            request.bucket(),
            request.objectKey(),
            request.fileName(),
            request.size(),
            request.contentType(),
            request.checksum(),
            request.status(),
            request.timestamp(),
            request.nonce(),
            request.signature()
        );
        MediaDtos.UploadCallbackResponse result = mediaService.callback(callback);
        if (result.mediaId() != null) {
            MediaAsset asset = assetMapper.selectById(result.mediaId());
            if (asset != null) {
                recordFingerprint(asset, request);
                if ("WAYPOINT".equalsIgnoreCase(asset.getType())) {
                    upsertWaypointFile(asset, request);
                }
            }
        }
        return new PilotMediaDtos.MediaUploadResultResponse(result.mediaId(), result.status(), result.message());
    }

    public PilotMediaDtos.GroupUploadCallbackResponse groupCallback(PilotMediaDtos.GroupUploadCallbackRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "items required", null);
        }
        int success = 0;
        int failed = 0;
        for (PilotMediaDtos.MediaUploadResultRequest item : request.items()) {
            try {
                reportUploadResult(item);
                success += 1;
            } catch (Exception ex) {
                failed += 1;
            }
        }
        return new PilotMediaDtos.GroupUploadCallbackResponse(request.items().size(), success, failed);
    }

    public IPage<WaypointFile> pageWaypoints(String projectId, String status, Boolean favorite, String keyword, long page, long size) {
        Page<WaypointFile> pager = new Page<>(page, size);
        waypointFileMapper.selectPage(pager, buildWaypointWrapper(projectId, status, favorite, keyword));
        return pager;
    }

    public List<WaypointFile> listWaypoints(String projectId, String status, Boolean favorite, String keyword) {
        return waypointFileMapper.selectList(buildWaypointWrapper(projectId, status, favorite, keyword));
    }

    public WaypointFile getWaypoint(Long id) {
        WaypointFile file = waypointFileMapper.selectById(id);
        if (file == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Waypoint file not found", String.valueOf(id));
        }
        return file;
    }

    public PilotMediaDtos.WaypointDuplicateResponse checkDuplicate(String projectId, String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "name required", null);
        }
        LambdaQueryWrapper<WaypointFile> wrapper = new LambdaQueryWrapper<WaypointFile>()
            .eq(WaypointFile::getName, storageService.sanitizeFileName(name));
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq(WaypointFile::getProjectId, projectId.trim());
        }
        if (excludeId != null) {
            wrapper.ne(WaypointFile::getId, excludeId);
        }
        WaypointFile existing = waypointFileMapper.selectOne(wrapper.last("limit 1"));
        return new PilotMediaDtos.WaypointDuplicateResponse(existing != null, existing == null ? null : existing.getId());
    }

    @Transactional
    public PilotMediaDtos.WaypointCollectResponse collectWaypoints(PilotMediaDtos.WaypointCollectRequest request) {
        if (request == null || request.ids() == null || request.ids().isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "ids required", null);
        }
        boolean favorite = request.favorite();
        if (favorite && favoriteLimit > 0) {
            long current = waypointFileMapper.selectCount(
                new LambdaQueryWrapper<WaypointFile>().eq(WaypointFile::getFavorite, true)
            );
            long adding = request.ids().size();
            if (current + adding > favoriteLimit) {
                throw new ApiException(ErrorCode.CONFLICT, "Favorite limit exceeded", String.valueOf(favoriteLimit));
            }
        }
        int updated = 0;
        for (Long id : request.ids()) {
            if (id == null) {
                continue;
            }
            WaypointFile file = waypointFileMapper.selectById(id);
            if (file == null) {
                continue;
            }
            if (file.getFavorite() != null && file.getFavorite() == favorite) {
                continue;
            }
            file.setFavorite(favorite);
            waypointFileMapper.updateById(file);
            updated += 1;
        }
        return new PilotMediaDtos.WaypointCollectResponse(updated, favorite);
    }

    public PilotMediaDtos.WaypointDownloadResponse downloadLocation(Long id) {
        WaypointFile file = getWaypoint(id);
        if (file.getObjectKey() == null || file.getObjectKey().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "objectKey required", String.valueOf(id));
        }
        Instant expiresAt = Instant.now().plusSeconds(waypointExpireSeconds);
        if (file.getExpiresAt() != null && file.getExpiresAt().isBefore(expiresAt)) {
            expiresAt = file.getExpiresAt();
        }
        String url = buildWaypointDownloadUrl(id, expiresAt);
        return new PilotMediaDtos.WaypointDownloadResponse(id, url, expiresAt);
    }

    public MediaFile loadWaypointFile(Long id, Long expires, String token) {
        WaypointFile file = getWaypoint(id);
        validateWaypointToken(file, expires, token);
        try {
            var path = storageService.resolvePath(file.getObjectKey());
            if (!Files.exists(path)) {
                throw new ApiException(ErrorCode.NOT_FOUND, "Waypoint file not found", file.getObjectKey());
            }
            Resource resource = new PathResource(path);
            Long size = file.getSize();
            if (size == null) {
                size = Files.size(path);
            }
            return new MediaFile(resource, "application/octet-stream", size, file.getName());
        } catch (Exception ex) {
            if (ex instanceof ApiException) {
                throw (ApiException) ex;
            }
            throw new ApiException(ErrorCode.UNKNOWN, "Failed to load waypoint file", ex.getMessage());
        }
    }

    private LambdaQueryWrapper<WaypointFile> buildWaypointWrapper(String projectId, String status, Boolean favorite, String keyword) {
        LambdaQueryWrapper<WaypointFile> wrapper = new LambdaQueryWrapper<>();
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq(WaypointFile::getProjectId, projectId.trim());
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(WaypointFile::getStatus, status.trim().toUpperCase());
        }
        if (favorite != null) {
            wrapper.eq(WaypointFile::getFavorite, favorite);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(WaypointFile::getName, keyword.trim());
        }
        wrapper.orderByDesc(WaypointFile::getCreatedAt);
        return wrapper;
    }

    private MediaFingerprint lookupFingerprint(String fingerprint) {
        if (fingerprint == null || fingerprint.isBlank()) {
            return null;
        }
        CachedFingerprint cached = fingerprintCache.get(fingerprint);
        if (cached != null && !cached.isExpired()) {
            return cached.record();
        }
        MediaFingerprint existing = fingerprintMapper.selectOne(
            new LambdaQueryWrapper<MediaFingerprint>().eq(MediaFingerprint::getFingerprint, fingerprint).last("limit 1")
        );
        if (existing != null) {
            fingerprintCache.put(fingerprint, new CachedFingerprint(existing, Instant.now().plusSeconds(fingerprintCacheSeconds)));
        }
        return existing;
    }

    private void recordFingerprint(MediaAsset asset, PilotMediaDtos.MediaUploadResultRequest request) {
        String fingerprint = resolveFingerprint(request.fileName(), request.size(), request.checksum(), request.fingerprint());
        if (fingerprint == null) {
            return;
        }
        MediaFingerprint existing = fingerprintMapper.selectOne(
            new LambdaQueryWrapper<MediaFingerprint>().eq(MediaFingerprint::getFingerprint, fingerprint).last("limit 1")
        );
        if (existing != null) {
            return;
        }
        MediaFingerprint record = new MediaFingerprint();
        record.setFingerprint(fingerprint);
        record.setMediaId(asset.getId());
        record.setObjectKey(asset.getObjectKey());
        record.setSize(request.size() == null ? asset.getSize() : request.size());
        record.setChecksum(trimToNull(request.checksum()));
        fingerprintMapper.insert(record);
        fingerprintCache.put(fingerprint, new CachedFingerprint(record, Instant.now().plusSeconds(fingerprintCacheSeconds)));
    }

    private void upsertWaypointFile(MediaAsset asset, PilotMediaDtos.MediaUploadResultRequest request) {
        WaypointFile file = waypointFileMapper.selectOne(
            new LambdaQueryWrapper<WaypointFile>().eq(WaypointFile::getMediaId, asset.getId()).last("limit 1")
        );
        if (file == null) {
            file = new WaypointFile();
            file.setMediaId(asset.getId());
            file.setProjectId(trimToNull(request.projectId()));
            file.setTaskId(request.taskId());
            file.setName(asset.getName());
            file.setBucket(asset.getBucket());
            file.setObjectKey(asset.getObjectKey());
            file.setFavorite(false);
            file.setSource("PILOT");
        }
        file.setStatus(resolveUploadStatus(request.status()));
        if (request.size() != null) {
            file.setSize(request.size());
        } else if (asset.getSize() != null) {
            file.setSize(asset.getSize());
        }
        if (request.checksum() != null) {
            file.setChecksum(trimToNull(request.checksum()));
        }
        file.setUploadedAt(Instant.now());
        validateIntegrity(file, asset, request);
        if (file.getId() == null) {
            waypointFileMapper.insert(file);
        } else {
            waypointFileMapper.updateById(file);
        }
    }

    private void validateIntegrity(WaypointFile file, MediaAsset asset, PilotMediaDtos.MediaUploadResultRequest request) {
        if (request.size() != null && asset.getSize() != null && !asset.getSize().equals(request.size())) {
            file.setStatus("FAILED");
        }
        if (request.checksum() != null && asset.getChecksum() != null && !asset.getChecksum().equalsIgnoreCase(request.checksum())) {
            file.setStatus("FAILED");
        }
    }

    private String resolveFingerprint(String fileName, Long size, String checksum, String fingerprint) {
        if (fingerprint != null && !fingerprint.isBlank()) {
            return fingerprint.trim();
        }
        String name = fileName == null ? "" : fileName.trim();
        String sizeValue = size == null ? "" : String.valueOf(size);
        String checksumValue = checksum == null ? "" : checksum.trim();
        String raw = name + "|" + sizeValue + "|" + checksumValue;
        if (raw.isBlank()) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hashed);
        } catch (Exception ex) {
            return null;
        }
    }

    private String resolveUploadStatus(String status) {
        if (status == null || status.isBlank()) {
            return "AVAILABLE";
        }
        String value = status.trim().toUpperCase();
        if (value.equals("FAILED") || value.equals("ERROR")) {
            return "FAILED";
        }
        return "AVAILABLE";
    }

    private String ensureUniqueWaypointName(String name, String projectId) {
        String candidate = name;
        int attempt = 0;
        while (isDuplicateName(candidate, projectId) && attempt < 5) {
            candidate = appendSuffix(name, attempt);
            attempt += 1;
        }
        return candidate;
    }

    private boolean isDuplicateName(String name, String projectId) {
        LambdaQueryWrapper<WaypointFile> wrapper = new LambdaQueryWrapper<WaypointFile>()
            .eq(WaypointFile::getName, name);
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq(WaypointFile::getProjectId, projectId.trim());
        }
        return waypointFileMapper.selectCount(wrapper) > 0;
    }

    private String appendSuffix(String name, int attempt) {
        String suffix = "_" + (attempt + 1);
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            return name.substring(0, dot) + suffix + name.substring(dot);
        }
        return name + suffix;
    }

    private String buildWaypointDownloadUrl(Long id, Instant expiresAt) {
        long expires = expiresAt == null ? Instant.now().plusSeconds(waypointExpireSeconds).getEpochSecond() : expiresAt.getEpochSecond();
        String payload = id + ":" + expires;
        String token = sign(waypointSecret, payload);
        String url = "/api/pilot/waypoint-files/download?id=" + id + "&expires=" + expires;
        if (token != null) {
            url += "&token=" + token;
        }
        return url;
    }

    private void validateWaypointToken(WaypointFile file, Long expires, String token) {
        if (waypointSecret.isBlank()) {
            return;
        }
        if (expires == null || token == null || token.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "download token required", null);
        }
        long now = Instant.now().getEpochSecond();
        if (expires < now) {
            throw new ApiException(ErrorCode.INVALID_STATE, "download token expired", String.valueOf(expires));
        }
        String payload = file.getId() + ":" + expires;
        String expected = sign(waypointSecret, payload);
        if (expected != null && !expected.equals(token)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid download token", null);
        }
    }

    private String sign(String secret, String payload) {
        if (secret == null || secret.isBlank()) {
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

    public record MediaFile(Resource resource, String contentType, Long size, String fileName) {}

    private record CachedFingerprint(MediaFingerprint record, Instant expiresAt) {
        boolean isExpired() {
            return expiresAt != null && expiresAt.isBefore(Instant.now());
        }
    }
}
