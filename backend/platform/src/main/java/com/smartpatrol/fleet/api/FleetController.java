package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.FleetService;
import com.smartpatrol.fleet.application.FleetSummary;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fleet")
public class FleetController {
    private final FleetService fleetService;

    public FleetController(FleetService fleetService) {
        this.fleetService = fleetService;
    }

    @GetMapping("/summary")
    public ApiResponse<FleetSummary> summary() {
        return ApiResponse.ok(fleetService.getSummary());
    }
}
