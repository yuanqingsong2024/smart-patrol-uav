package com.smartpatrol.fleet.api;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.smartpatrol.fleet.application.DockService;
import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/docks")
public class DockSyncController {
    private final DockService dockService;

    public DockSyncController(DockService dockService) {
        this.dockService = dockService;
    }

    @PostMapping("/sync")
    @SaCheckLogin
    public ApiResponse<DockDtos.DockResponse> sync(@Valid @RequestBody DockDtos.DockSyncRequest request) {
        DockSite dock = dockService.sync(request);
        return ApiResponse.ok(DockDtos.DockResponse.from(dock));
    }
}
