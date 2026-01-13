package com.smartpatrol.alert.api;

import com.smartpatrol.alert.application.AlertService;
import com.smartpatrol.alert.application.AlertSummary;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {
    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/summary")
    public ApiResponse<AlertSummary> summary() {
        return ApiResponse.ok(alertService.getSummary());
    }
}
