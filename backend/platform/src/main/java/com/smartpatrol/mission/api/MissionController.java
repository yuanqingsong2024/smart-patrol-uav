package com.smartpatrol.mission.api;

import com.smartpatrol.mission.application.MissionService;
import com.smartpatrol.mission.application.MissionSummary;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/missions")
public class MissionController {
    private final MissionService missionService;

    public MissionController(MissionService missionService) {
        this.missionService = missionService;
    }

    @GetMapping("/summary")
    public ApiResponse<MissionSummary> summary() {
        return ApiResponse.ok(missionService.getSummary());
    }
}
