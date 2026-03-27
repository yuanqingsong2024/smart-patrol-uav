package com.smartpatrol.media.api;

import com.smartpatrol.media.application.PilotMediaService;
import com.smartpatrol.media.application.PilotMediaService.MediaFile;
import com.smartpatrol.media.domain.WaypointFile;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pilot")
public class PilotMediaController {
    private final PilotMediaService pilotMediaService;

    public PilotMediaController(PilotMediaService pilotMediaService) {
        this.pilotMediaService = pilotMediaService;
    }

    @PostMapping("/media/fast-upload")
    public ApiResponse<PilotMediaDtos.FastUploadResponse> fastUpload(
        @RequestBody PilotMediaDtos.FastUploadRequest request
    ) {
        return ApiResponse.ok(pilotMediaService.fastUpload(request));
    }

    @GetMapping("/media/fingerprint")
    public ApiResponse<PilotMediaDtos.FingerprintResponse> fingerprint(
        @RequestParam(required = false) String fileName,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String checksum,
        @RequestParam(required = false) String fingerprint
    ) {
        return ApiResponse.ok(pilotMediaService.obtainFingerprint(fileName, size, checksum, fingerprint));
    }

    @PostMapping("/media/credentials")
    public ApiResponse<MediaDtos.UploadCredentialResponse> mediaCredential(
        @RequestBody PilotMediaDtos.MediaCredentialRequest request
    ) {
        return ApiResponse.ok(pilotMediaService.issueMediaCredential(request));
    }

    @PostMapping("/media/upload/result")
    public ApiResponse<PilotMediaDtos.MediaUploadResultResponse> mediaUploadResult(
        @RequestBody PilotMediaDtos.MediaUploadResultRequest request
    ) {
        return ApiResponse.ok(pilotMediaService.reportUploadResult(request));
    }

    @PostMapping("/media/upload/group-callback")
    public ApiResponse<PilotMediaDtos.GroupUploadCallbackResponse> mediaGroupCallback(
        @RequestBody PilotMediaDtos.GroupUploadCallbackRequest request
    ) {
        return ApiResponse.ok(pilotMediaService.groupCallback(request));
    }

    @GetMapping("/waypoint-files")
    public ApiResponse<Object> listWaypoints(
        @RequestParam(required = false) String projectId,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Boolean favorite,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            var pager = pilotMediaService.pageWaypoints(projectId, status, favorite, keyword, p, s);
            var response = PageResponse.from(pager.convert(this::toWaypointResponse));
            return ApiResponse.ok(response);
        }
        List<PilotMediaDtos.WaypointListResponse> result = pilotMediaService
            .listWaypoints(projectId, status, favorite, keyword)
            .stream()
            .map(this::toWaypointResponse)
            .collect(Collectors.toList());
        return ApiResponse.ok(result);
    }

    @GetMapping("/waypoint-files/{id}")
    public ApiResponse<PilotMediaDtos.WaypointListResponse> waypointDetail(@PathVariable Long id) {
        return ApiResponse.ok(toWaypointResponse(pilotMediaService.getWaypoint(id)));
    }

    @PostMapping("/waypoint-files/credentials")
    public ApiResponse<MediaDtos.UploadCredentialResponse> waypointCredential(
        @RequestBody PilotMediaDtos.WaypointCredentialRequest request
    ) {
        return ApiResponse.ok(pilotMediaService.issueWaypointCredential(request));
    }

    @GetMapping("/waypoint-files/duplicate")
    public ApiResponse<PilotMediaDtos.WaypointDuplicateResponse> waypointDuplicate(
        @RequestParam(required = false) String projectId,
        @RequestParam String name,
        @RequestParam(required = false) Long excludeId
    ) {
        return ApiResponse.ok(pilotMediaService.checkDuplicate(projectId, name, excludeId));
    }

    @PostMapping("/waypoint-files/upload/result")
    public ApiResponse<PilotMediaDtos.MediaUploadResultResponse> waypointUploadResult(
        @RequestBody PilotMediaDtos.MediaUploadResultRequest request
    ) {
        return ApiResponse.ok(pilotMediaService.reportUploadResult(request));
    }

    @PostMapping("/waypoint-files/collect")
    public ApiResponse<PilotMediaDtos.WaypointCollectResponse> collectWaypoints(
        @RequestBody PilotMediaDtos.WaypointCollectRequest request
    ) {
        return ApiResponse.ok(pilotMediaService.collectWaypoints(request));
    }

    @GetMapping("/waypoint-files/{id}/download-location")
    public ApiResponse<PilotMediaDtos.WaypointDownloadResponse> waypointDownloadLocation(@PathVariable Long id) {
        return ApiResponse.ok(pilotMediaService.downloadLocation(id));
    }

    @GetMapping("/waypoint-files/download")
    public ResponseEntity<Resource> waypointDownload(
        @RequestParam("id") Long id,
        @RequestParam("expires") Long expires,
        @RequestParam(value = "token", required = false) String token
    ) {
        MediaFile file = pilotMediaService.loadWaypointFile(id, expires, token);
        String filename = file.fileName() == null ? "file" : file.fileName();
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"");
        if (file.size() != null && file.size() >= 0) {
            builder.contentLength(file.size());
        }
        return builder.body(file.resource());
    }

    private PilotMediaDtos.WaypointListResponse toWaypointResponse(WaypointFile file) {
        return new PilotMediaDtos.WaypointListResponse(
            file.getId(),
            file.getName(),
            file.getStatus(),
            file.getProjectId(),
            file.getTaskId(),
            file.getMediaId(),
            file.getBucket(),
            file.getObjectKey(),
            file.getSize(),
            file.getChecksum(),
            file.getFavorite(),
            file.getUploadedAt(),
            file.getExpiresAt(),
            file.getCreatedAt(),
            file.getUpdatedAt()
        );
    }
}
