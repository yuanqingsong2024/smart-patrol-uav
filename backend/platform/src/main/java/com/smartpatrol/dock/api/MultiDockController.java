package com.smartpatrol.dock.api;

import com.smartpatrol.dock.application.MultiDockService;
import com.smartpatrol.shared.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/docks")
public class MultiDockController {
    private final MultiDockService multiDockService;

    public MultiDockController(MultiDockService multiDockService) {
        this.multiDockService = multiDockService;
    }

    @GetMapping("/status")
    public ApiResponse<List<MultiDockDtos.DockStatusSummary>> status() {
        return ApiResponse.ok(multiDockService.listDockStatuses());
    }

    @PostMapping("/assign")
    public ApiResponse<MultiDockDtos.DockAssignmentResponse> assign(
        @RequestBody MultiDockDtos.DockAssignmentRequest request
    ) {
        return ApiResponse.ok(multiDockService.assignDock(request));
    }

    @PostMapping("/schedule")
    public ApiResponse<MultiDockDtos.DockScheduleResponse> schedule(
        @RequestBody MultiDockDtos.DockScheduleRequest request
    ) {
        return ApiResponse.ok(multiDockService.schedule(request));
    }
}
