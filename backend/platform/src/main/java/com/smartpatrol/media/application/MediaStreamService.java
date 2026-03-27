package com.smartpatrol.media.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.media.api.MediaDtos;
import com.smartpatrol.media.domain.MediaStreamIndex;
import com.smartpatrol.media.infrastructure.MediaStreamIndexMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MediaStreamService {
    private static final long DEFAULT_SIGN_EXPIRE_SECONDS = 600L;

    private final MediaStreamIndexMapper streamMapper;
    private final String signingSecret;
    private final long signExpireSeconds;

    public MediaStreamService(
        MediaStreamIndexMapper streamMapper,
        @Value("${media.stream.secret:}") String signingSecret,
        @Value("${media.stream.expire-seconds:600}") long signExpireSeconds
    ) {
        this.streamMapper = streamMapper;
        this.signingSecret = signingSecret == null ? "" : signingSecret.trim();
        this.signExpireSeconds = signExpireSeconds <= 0 ? DEFAULT_SIGN_EXPIRE_SECONDS : signExpireSeconds;
    }

    public List<MediaStreamIndex> list(String type, String status, String projectId, Long taskId, Long deviceId) {
        return streamMapper.selectList(buildWrapper(type, status, projectId, taskId, deviceId));
    }

    public IPage<MediaStreamIndex> page(
        String type,
        String status,
        String projectId,
        Long taskId,
        Long deviceId,
        long page,
        long size
    ) {
        Page<MediaStreamIndex> pager = new Page<>(page, size);
        streamMapper.selectPage(pager, buildWrapper(type, status, projectId, taskId, deviceId));
        return pager;
    }

    public MediaStreamIndex get(Long id) {
        MediaStreamIndex index = streamMapper.selectById(id);
        if (index == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Media stream not found", String.valueOf(id));
        }
        return index;
    }

    @Transactional
    public MediaStreamIndex upsert(MediaDtos.MediaStreamUpsertRequest request) {
        if (request == null || request.url() == null || request.url().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "url required", null);
        }
        MediaStreamIndex index = null;
        if (request.streamId() != null && !request.streamId().isBlank()) {
            index = streamMapper.selectOne(
                new LambdaQueryWrapper<MediaStreamIndex>()
                    .eq(MediaStreamIndex::getStreamId, request.streamId())
                    .orderByDesc(MediaStreamIndex::getCreatedAt)
                    .last("limit 1")
            );
        }
        if (index == null) {
            index = new MediaStreamIndex();
            index.setStreamId(trimToNull(request.streamId()));
        }
        if (request.type() != null) {
            index.setType(request.type().trim().toUpperCase());
        } else if (index.getType() == null) {
            index.setType("LIVE");
        }
        if (request.name() != null) {
            index.setName(request.name().trim());
        }
        index.setUrl(request.url().trim());
        if (request.protocol() != null) {
            index.setProtocol(request.protocol().trim().toLowerCase());
        }
        if (request.source() != null) {
            index.setSource(request.source().trim().toUpperCase());
        }
        if (request.status() != null) {
            index.setStatus(request.status().trim().toUpperCase());
        } else if (index.getStatus() == null) {
            index.setStatus("ACTIVE");
        }
        if (request.projectId() != null) {
            index.setProjectId(trimToNull(request.projectId()));
        }
        if (request.taskId() != null) {
            index.setTaskId(request.taskId());
        }
        if (request.deviceId() != null) {
            index.setDeviceId(request.deviceId());
        }
        if (request.mediaId() != null) {
            index.setMediaId(request.mediaId());
        }
        if (request.startedAt() != null) {
            index.setStartedAt(request.startedAt());
        }
        if (request.endedAt() != null) {
            index.setEndedAt(request.endedAt());
        }
        if (request.expiresAt() != null) {
            index.setExpiresAt(request.expiresAt());
        }
        if (index.getId() == null) {
            streamMapper.insert(index);
        } else {
            streamMapper.updateById(index);
        }
        return index;
    }

    public MediaDtos.MediaStreamSignResponse sign(Long id) {
        MediaStreamIndex index = get(id);
        if (index.getUrl() == null || index.getUrl().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Stream url missing", String.valueOf(id));
        }
        Instant now = Instant.now();
        if (index.getExpiresAt() != null && index.getExpiresAt().isBefore(now)) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Stream expired", String.valueOf(id));
        }
        Instant expiresAt = now.plusSeconds(signExpireSeconds);
        if (index.getExpiresAt() != null && index.getExpiresAt().isBefore(expiresAt)) {
            expiresAt = index.getExpiresAt();
        }
        String signedUrl = buildSignedUrl(index, expiresAt);
        return new MediaDtos.MediaStreamSignResponse(index.getId(), signedUrl, expiresAt);
    }

    private LambdaQueryWrapper<MediaStreamIndex> buildWrapper(
        String type,
        String status,
        String projectId,
        Long taskId,
        Long deviceId
    ) {
        LambdaQueryWrapper<MediaStreamIndex> wrapper = new LambdaQueryWrapper<>();
        if (type != null && !type.isBlank()) {
            wrapper.eq(MediaStreamIndex::getType, type.trim().toUpperCase());
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MediaStreamIndex::getStatus, status.trim().toUpperCase());
        }
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq(MediaStreamIndex::getProjectId, projectId.trim());
        }
        if (taskId != null) {
            wrapper.eq(MediaStreamIndex::getTaskId, taskId);
        }
        if (deviceId != null) {
            wrapper.eq(MediaStreamIndex::getDeviceId, deviceId);
        }
        wrapper.orderByDesc(MediaStreamIndex::getCreatedAt);
        return wrapper;
    }

    private String buildSignedUrl(MediaStreamIndex index, Instant expiresAt) {
        if (signingSecret.isBlank()) {
            return index.getUrl();
        }
        long expires = expiresAt == null ? Instant.now().plusSeconds(signExpireSeconds).getEpochSecond() : expiresAt.getEpochSecond();
        String payload = index.getId() + ":" + index.getUrl() + ":" + expires;
        String token = sign(payload);
        if (token == null) {
            return index.getUrl();
        }
        String separator = index.getUrl().contains("?") ? "&" : "?";
        return index.getUrl() + separator + "expires=" + expires + "&token=" + token;
    }

    private String sign(String payload) {
        if (signingSecret.isBlank()) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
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
}
