package com.smartpatrol.media.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.media.application.MediaService;
import com.smartpatrol.media.application.MediaStreamService;
import com.smartpatrol.media.application.MediaSummary;
import com.smartpatrol.media.domain.MediaAsset;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;

@RestController
@RequestMapping("/api/media")
public class MediaController {
    private final MediaService mediaService;
    private final MediaStreamService mediaStreamService;

    public MediaController(MediaService mediaService, MediaStreamService mediaStreamService) {
        this.mediaService = mediaService;
        this.mediaStreamService = mediaStreamService;
    }

    @GetMapping("/summary")
    @SaCheckPermission("media.view")
    public ApiResponse<MediaSummary> summary() {
        return ApiResponse.ok(mediaService.getSummary());
    }

    @GetMapping
    @SaCheckPermission("media.view")
    public ApiResponse<Object> list(
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String projectId,
        @RequestParam(required = false) Long taskId,
        @RequestParam(required = false, defaultValue = "false") boolean includeDeleted,
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            var pager = mediaService.page(type, status, projectId, taskId, includeDeleted, p, s);
            var response = PageResponse.from(pager.convert(MediaDtos.MediaResponse::from));
            return ApiResponse.ok(response);
        }
        List<MediaDtos.MediaResponse> result = mediaService
            .list(type, status, projectId, taskId, includeDeleted)
            .stream()
            .map(MediaDtos.MediaResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(result);
    }

    @GetMapping("/{id}")
    @SaCheckPermission("media.view")
    public ApiResponse<MediaDtos.MediaResponse> get(@PathVariable Long id) {
        MediaAsset asset = mediaService.get(id);
        return ApiResponse.ok(MediaDtos.MediaResponse.from(asset));
    }

    @PostMapping("/upload/credentials")
    @SaCheckPermission("media.upload")
    public ApiResponse<MediaDtos.UploadCredentialResponse> issueCredential(
        @RequestBody MediaDtos.UploadCredentialRequest request
    ) {
        return ApiResponse.ok(mediaService.issueCredential(request));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SaCheckPermission("media.upload")
    public ApiResponse<MediaDtos.UploadResultResponse> upload(
        @RequestParam(value = "uploadId", required = false) String uploadId,
        @RequestParam(value = "signature", required = false) String signature,
        @RequestParam(value = "timestamp", required = false) Long timestamp,
        @RequestHeader(value = "X-Upload-Id", required = false) String uploadIdHeader,
        @RequestHeader(value = "X-Upload-Signature", required = false) String signatureHeader,
        @RequestPart("file") MultipartFile file
    ) {
        String resolvedUploadId = uploadId == null || uploadId.isBlank() ? uploadIdHeader : uploadId;
        String resolvedSignature = signature == null || signature.isBlank() ? signatureHeader : signature;
        return ApiResponse.ok(mediaService.upload(resolvedUploadId, resolvedSignature, timestamp, file));
    }

    @PostMapping("/upload/callback")
    @SaCheckPermission("media.upload")
    public ApiResponse<MediaDtos.UploadCallbackResponse> callback(
        @RequestBody MediaDtos.UploadCallbackRequest request
    ) {
        return ApiResponse.ok(mediaService.callback(request));
    }

    @GetMapping("/{id}/preview")
    @SaCheckPermission("media.view")
    public ApiResponse<MediaDtos.MediaPreviewResponse> preview(@PathVariable Long id) {
        return ApiResponse.ok(mediaService.preview(id));
    }

    @GetMapping("/preview")
    public ResponseEntity<Resource> previewFile(
        @RequestParam("id") Long id,
        @RequestParam("expires") Long expires,
        @RequestParam(value = "token", required = false) String token
    ) {
        MediaService.MediaFile file = mediaService.loadPreviewFile(id, expires, token);
        MediaType mediaType = file.contentType() == null || file.contentType().isBlank()
            ? MediaType.APPLICATION_OCTET_STREAM
            : MediaType.parseMediaType(file.contentType());
        String filename = file.fileName() == null ? "file" : file.fileName();
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
            .contentType(mediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"");
        if (file.size() != null && file.size() >= 0) {
            builder.contentLength(file.size());
        }
        return builder.body(file.resource());
    }

    @DeleteMapping("/{id}")
    @SaCheckPermission("media.delete")
    public ApiResponse<MediaDtos.MediaDeleteResponse> delete(
        @PathVariable Long id,
        @RequestParam(value = "purge", required = false, defaultValue = "false") boolean purge
    ) {
        return ApiResponse.ok(mediaService.delete(id, purge));
    }

    @GetMapping("/streams")
    @SaCheckPermission("media.view")
    public ApiResponse<Object> listStreams(
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String projectId,
        @RequestParam(required = false) Long taskId,
        @RequestParam(required = false) Long deviceId,
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            var pager = mediaStreamService.page(type, status, projectId, taskId, deviceId, p, s);
            var response = PageResponse.from(pager.convert(MediaDtos.MediaStreamResponse::from));
            return ApiResponse.ok(response);
        }
        List<MediaDtos.MediaStreamResponse> result = mediaStreamService
            .list(type, status, projectId, taskId, deviceId)
            .stream()
            .map(MediaDtos.MediaStreamResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(result);
    }

    @GetMapping("/streams/{id}")
    @SaCheckPermission("media.view")
    public ApiResponse<MediaDtos.MediaStreamResponse> getStream(@PathVariable Long id) {
        return ApiResponse.ok(MediaDtos.MediaStreamResponse.from(mediaStreamService.get(id)));
    }

    @PostMapping("/streams")
    @SaCheckPermission("media.upload")
    public ApiResponse<MediaDtos.MediaStreamResponse> upsertStream(
        @RequestBody MediaDtos.MediaStreamUpsertRequest request
    ) {
        return ApiResponse.ok(MediaDtos.MediaStreamResponse.from(mediaStreamService.upsert(request)));
    }

    @PostMapping("/streams/{id}/sign")
    @SaCheckPermission("media.view")
    public ApiResponse<MediaDtos.MediaStreamSignResponse> signStream(@PathVariable Long id) {
        return ApiResponse.ok(mediaStreamService.sign(id));
    }
}
