package com.smartpatrol.dashboard.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.dashboard.application.AlertFeedItem;
import com.smartpatrol.dashboard.application.DeviceSummaryCard;
import com.smartpatrol.dashboard.application.MapCluster;
import com.smartpatrol.dashboard.application.MapPoint;
import com.smartpatrol.dashboard.application.OverviewMetrics;
import com.smartpatrol.dashboard.application.OverviewService;
import com.smartpatrol.dashboard.application.TrendPoint;
import com.smartpatrol.dashboard.application.WeatherSnapshot;
import com.smartpatrol.shared.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/overview")
public class OverviewController {
    private final OverviewService overviewService;

    public OverviewController(OverviewService overviewService) {
        this.overviewService = overviewService;
    }

    @GetMapping("/metrics")
    @SaCheckPermission("dashboard.view")
    public ApiResponse<OverviewMetrics> metrics() {
        return ApiResponse.ok(overviewService.getMetrics());
    }

    @GetMapping("/map")
    @SaCheckPermission("dashboard.view")
    public ApiResponse<List<MapPoint>> map(@RequestParam(name = "limit", required = false) Integer limit) {
        return ApiResponse.ok(overviewService.getMapPoints(limit));
    }

    @GetMapping("/map/clusters")
    @SaCheckPermission("dashboard.view")
    public ApiResponse<List<MapCluster>> mapClusters(
        @RequestParam(name = "zoom", required = false) Integer zoom,
        @RequestParam(name = "minLat", required = false) Double minLat,
        @RequestParam(name = "maxLat", required = false) Double maxLat,
        @RequestParam(name = "minLng", required = false) Double minLng,
        @RequestParam(name = "maxLng", required = false) Double maxLng,
        @RequestParam(name = "limit", required = false) Integer limit
    ) {
        return ApiResponse.ok(overviewService.getMapClusters(zoom, minLat, maxLat, minLng, maxLng, limit));
    }

    @GetMapping("/trends")
    @SaCheckPermission("dashboard.view")
    public ApiResponse<List<TrendPoint>> trends(@RequestParam(name = "days", required = false) Integer days) {
        return ApiResponse.ok(overviewService.getTrends(days));
    }

    @GetMapping("/alerts")
    @SaCheckPermission("dashboard.view")
    public ApiResponse<List<AlertFeedItem>> alerts(@RequestParam(name = "limit", required = false) Integer limit) {
        return ApiResponse.ok(overviewService.getAlerts(limit));
    }

    @GetMapping("/device-summary")
    @SaCheckPermission("dashboard.view")
    public ApiResponse<List<DeviceSummaryCard>> deviceSummary(@RequestParam(name = "limit", required = false) Integer limit) {
        return ApiResponse.ok(overviewService.getDeviceSummaryCards(limit));
    }

    @GetMapping("/weather")
    @SaCheckPermission("dashboard.view")
    public ApiResponse<WeatherSnapshot> weather() {
        return ApiResponse.ok(overviewService.getWeather());
    }
}
