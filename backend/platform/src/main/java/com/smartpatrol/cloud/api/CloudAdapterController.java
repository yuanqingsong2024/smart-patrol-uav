package com.smartpatrol.cloud.api;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.smartpatrol.cloud.application.CloudAdapterService;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cloud")
public class CloudAdapterController {
    private final CloudAdapterService cloudAdapterService;

    public CloudAdapterController(CloudAdapterService cloudAdapterService) {
        this.cloudAdapterService = cloudAdapterService;
    }

    @GetMapping("/status")
    @SaCheckLogin
    public ApiResponse<CloudAdapterDtos.StatusResponse> status() {
        return ApiResponse.ok(CloudAdapterDtos.StatusResponse.from(cloudAdapterService.status()));
    }
}
