package com.smartpatrol.plan.application;

import com.smartpatrol.plan.api.PlanDtos;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.infrastructure.PlanMapper;
import com.smartpatrol.route.application.RouteService;
import com.smartpatrol.route.domain.RouteEntity;
import com.smartpatrol.route.domain.RouteWaypoint;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PlanDjiTaskModelService {
    private static final String DEFAULT_VERSION = "1.0";
    private static final Set<String> SUPPORTED_VERSIONS = Set.of("1.0", "1.1");
    private static final double MIN_LATITUDE = -90.0;
    private static final double MAX_LATITUDE = 90.0;
    private static final double MIN_LONGITUDE = -180.0;
    private static final double MAX_LONGITUDE = 180.0;
    private static final double MIN_ALTITUDE = 0.0;
    private static final double MIN_SPEED = 0.1;
    private static final int MIN_WAYPOINTS = 2;

    private final PlanMapper planMapper;
    private final RouteService routeService;
    private final double defaultSpeed;
    private final double maxSpeed;
    private final double defaultAltitude;
    private final double maxAltitude;

    public PlanDjiTaskModelService(
        PlanMapper planMapper,
        RouteService routeService,
        @Value("${route.default-speed:8}") double defaultSpeed,
        @Value("${route.max-speed:25}") double maxSpeed,
        @Value("${route.default-altitude:50}") double defaultAltitude,
        @Value("${route.max-altitude:500}") double maxAltitude
    ) {
        this.planMapper = planMapper;
        this.routeService = routeService;
        this.defaultSpeed = defaultSpeed <= 0 ? 8.0 : defaultSpeed;
        this.maxSpeed = Math.max(maxSpeed, MIN_SPEED);
        this.defaultAltitude = Math.max(defaultAltitude, MIN_ALTITUDE);
        this.maxAltitude = Math.max(maxAltitude, MIN_ALTITUDE);
    }

    public PlanDtos.DjiTaskModelResponse build(Long planId, String version) {
        Plan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Plan not found", String.valueOf(planId));
        }
        if (plan.getRouteId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "routeId required for plan", String.valueOf(planId));
        }
        RouteEntity route = routeService.get(plan.getRouteId());
        List<RouteWaypoint> waypoints = routeService.listWaypoints(route.getId());
        if (waypoints.size() < MIN_WAYPOINTS) {
            throw new ApiException(ErrorCode.INVALID_STATE, "At least two waypoints required", waypoints.size());
        }
        VersionResolution resolved = resolveVersion(version);
        Map<String, Object> model = buildModel(plan, route, waypoints, resolved);
        return new PlanDtos.DjiTaskModelResponse(
            plan.getId(),
            route.getId(),
            resolved.version(),
            resolved.upgradedFrom(),
            model
        );
    }

    private Map<String, Object> buildModel(
        Plan plan,
        RouteEntity route,
        List<RouteWaypoint> waypoints,
        VersionResolution version
    ) {
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("templateVersion", version.version());
        model.put("name", route.getName());
        model.put("planId", plan.getId());
        model.put("routeId", route.getId());
        model.put("waylineType", "WAYPOINT");
        if (version.upgradedFrom() != null) {
            model.put("upgradedFrom", version.upgradedFrom());
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("defaultSpeed", defaultSpeed);
        params.put("maxSpeed", maxSpeed);
        params.put("defaultAltitude", defaultAltitude);
        params.put("maxAltitude", maxAltitude);
        model.put("params", params);
        model.put("waypoints", mapWaypoints(waypoints, version.version()));
        return model;
    }

    private List<Map<String, Object>> mapWaypoints(List<RouteWaypoint> waypoints, String version) {
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        int index = 1;
        for (RouteWaypoint waypoint : waypoints) {
            Double latitude = waypoint.getLatitude();
            Double longitude = waypoint.getLongitude();
            if (latitude == null || longitude == null) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoint latitude/longitude required", waypoint.getId());
            }
            if (latitude < MIN_LATITUDE || latitude > MAX_LATITUDE) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoint latitude out of range", latitude);
            }
            if (longitude < MIN_LONGITUDE || longitude > MAX_LONGITUDE) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoint longitude out of range", longitude);
            }
            Double altitude = waypoint.getAltitude() == null ? defaultAltitude : waypoint.getAltitude();
            if (altitude < MIN_ALTITUDE || altitude > maxAltitude) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoint altitude out of range", altitude);
            }
            Double speed = waypoint.getSpeed() == null ? defaultSpeed : waypoint.getSpeed();
            if (speed < MIN_SPEED || speed > maxSpeed) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoint speed out of range", speed);
            }
            String action = normalizeAction(waypoint.getAction());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("index", waypoint.getIdx() == null ? index : waypoint.getIdx());
            item.put("latitude", latitude);
            item.put("longitude", longitude);
            item.put("altitude", altitude);
            item.put("speed", speed);
            item.put("action", action);
            if ("1.1".equals(version)) {
                item.put("turnMode", "SMOOTH");
            }
            result.add(item);
            index += 1;
        }
        return result;
    }

    private String normalizeAction(String action) {
        if (action == null || action.isBlank()) {
            return "none";
        }
        String normalized = action.trim().toLowerCase(Locale.ROOT);
        if (!ActionCatalog.isAllowed(normalized)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoint action not supported", action);
        }
        return normalized;
    }

    private VersionResolution resolveVersion(String version) {
        if (version == null || version.isBlank()) {
            return new VersionResolution(DEFAULT_VERSION, null);
        }
        String normalized = version.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("v")) {
            normalized = normalized.substring(1);
        }
        if ("1".equals(normalized)) {
            normalized = "1.0";
        }
        if (!SUPPORTED_VERSIONS.contains(normalized)) {
            return new VersionResolution(DEFAULT_VERSION, normalized);
        }
        return new VersionResolution(normalized, null);
    }

    private record VersionResolution(String version, String upgradedFrom) {}

    private static final class ActionCatalog {
        private static final Set<String> ACTIONS = Set.of(
            "none",
            "hover",
            "photo",
            "video",
            "scan",
            "return",
            "land"
        );

        private static boolean isAllowed(String action) {
            return ACTIONS.contains(action);
        }
    }
}
