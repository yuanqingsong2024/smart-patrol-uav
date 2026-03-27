package com.smartpatrol.media.application;

import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaStorageService {
    private static final String DEFAULT_BUCKET = "media";

    private final Path root;
    private final String bucket;
    private final String uploadBaseUrl;
    private final String previewBaseUrl;

    public MediaStorageService(
        @Value("${media.storage.root:storage/media}") String root,
        @Value("${media.storage.bucket:media}") String bucket,
        @Value("${media.upload.base-url:}") String uploadBaseUrl,
        @Value("${media.preview.base-url:}") String previewBaseUrl
    ) {
        this.root = Paths.get(root == null || root.isBlank() ? "storage/media" : root).toAbsolutePath();
        this.bucket = bucket == null || bucket.isBlank() ? DEFAULT_BUCKET : bucket.trim();
        this.uploadBaseUrl = uploadBaseUrl == null ? "" : uploadBaseUrl.trim();
        this.previewBaseUrl = previewBaseUrl == null ? "" : previewBaseUrl.trim();
    }

    public String getBucket() {
        return bucket;
    }

    public String buildObjectKey(String fileName) {
        String safeName = sanitizeFileName(fileName);
        String datePrefix = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String uuid = UUID.randomUUID().toString().replace("-", "");
        return datePrefix + "/" + uuid + "_" + safeName;
    }

    public String buildUploadUrl() {
        if (uploadBaseUrl == null || uploadBaseUrl.isBlank()) {
            return "/api/media/upload";
        }
        return trimTrailingSlash(uploadBaseUrl);
    }

    public String buildPreviewBaseUrl() {
        if (previewBaseUrl == null || previewBaseUrl.isBlank()) {
            return "/api/media/preview";
        }
        return trimTrailingSlash(previewBaseUrl);
    }

    public Path resolvePath(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Object key required", null);
        }
        Path base = root.resolve(bucket).normalize();
        Path resolved = base.resolve(objectKey).normalize();
        if (!resolved.startsWith(base)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid object key", objectKey);
        }
        return resolved;
    }

    public void store(MultipartFile file, String objectKey) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Upload file required", null);
        }
        Path path = resolvePath(objectKey);
        try {
            Files.createDirectories(path.getParent());
            file.transferTo(path);
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.UNKNOWN, "Failed to store media", ex.getMessage());
        }
    }

    public boolean delete(String objectKey) {
        Path path = resolvePath(objectKey);
        try {
            return Files.deleteIfExists(path);
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.UNKNOWN, "Failed to delete media", ex.getMessage());
        }
    }

    public String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "file";
        }
        String normalized = fileName.replace("\\", "/");
        int slash = normalized.lastIndexOf('/');
        String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        String safe = base.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safe.isBlank()) {
            return "file";
        }
        return safe;
    }

    private String trimTrailingSlash(String value) {
        if (value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
