package com.smartpatrol.media.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("media_upload_session")
public class MediaUploadSession extends BaseEntity {
    @TableField("upload_id")
    private String uploadId;

    @TableField("request_id")
    private String requestId;

    @TableField("media_id")
    private Long mediaId;

    private String bucket;

    @TableField("object_key")
    private String objectKey;

    private MediaUploadStatus status = MediaUploadStatus.ISSUED;

    @TableField("expires_at")
    private Instant expiresAt;

    @TableField("callback_at")
    private Instant callbackAt;

    private String signature;

    public String getUploadId() {
        return uploadId;
    }

    public void setUploadId(String uploadId) {
        this.uploadId = uploadId;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public Long getMediaId() {
        return mediaId;
    }

    public void setMediaId(Long mediaId) {
        this.mediaId = mediaId;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public MediaUploadStatus getStatus() {
        return status;
    }

    public void setStatus(MediaUploadStatus status) {
        this.status = status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getCallbackAt() {
        return callbackAt;
    }

    public void setCallbackAt(Instant callbackAt) {
        this.callbackAt = callbackAt;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }
}
