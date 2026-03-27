package com.smartpatrol.alert.api;

import com.smartpatrol.alert.application.AlertService;
import com.smartpatrol.alert.application.AlertSummary;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    @GetMapping("/aggregate")
    public ApiResponse<AlertDtos.AlertAggregateResponse> aggregate(
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to,
        @RequestParam(required = false) String bucket,
        @RequestParam(required = false) String source,
        @RequestParam(required = false) String targetType
    ) {
        Instant fromInstant = parseInstant(from, "from");
        Instant toInstant = parseInstant(to, "to");
        return ApiResponse.ok(alertService.aggregate(fromInstant, toInstant, bucket, source, targetType));
    }

    private Instant parseInstant(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid timestamp", field);
        }
    }
}
