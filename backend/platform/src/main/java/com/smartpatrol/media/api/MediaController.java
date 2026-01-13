package com.smartpatrol.media.api;

import com.smartpatrol.media.application.MediaService;
import com.smartpatrol.media.application.MediaSummary;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/media")
public class MediaController {
    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @GetMapping("/summary")
    public ApiResponse<MediaSummary> summary() {
        return ApiResponse.ok(mediaService.getSummary());
    }
}
