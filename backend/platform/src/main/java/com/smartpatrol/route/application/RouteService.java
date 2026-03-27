package com.smartpatrol.route.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.route.api.RouteDtos;
import com.smartpatrol.route.domain.RouteEntity;
import com.smartpatrol.route.domain.RouteSimulation;
import com.smartpatrol.route.domain.RouteWaypoint;
import com.smartpatrol.route.infrastructure.RouteMapper;
import com.smartpatrol.route.infrastructure.RouteSimulationMapper;
import com.smartpatrol.route.infrastructure.RouteWaypointMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RouteService {
    private static final double MIN_LATITUDE = -90.0;
    private static final double MAX_LATITUDE = 90.0;
    private static final double MIN_LONGITUDE = -180.0;
    private static final double MAX_LONGITUDE = 180.0;
    private static final double MIN_ALTITUDE = 0.0;
    private static final double MIN_SPEED = 0.1;
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final double BATTERY_USAGE_PER_MINUTE = 1.2;
    private static final long DEFAULT_CACHE_SECONDS = 600L;

    private final RouteMapper routeMapper;
    private final RouteWaypointMapper waypointMapper;
    private final RouteSimulationMapper simulationMapper;
    private final long simulationCacheSeconds;
    private final double defaultSpeed;
    private final double maxSpeed;
    private final double maxAltitude;

    public RouteService(
        RouteMapper routeMapper,
        RouteWaypointMapper waypointMapper,
        RouteSimulationMapper simulationMapper,
        @Value("${route.simulation.cache-seconds:600}") long simulationCacheSeconds,
        @Value("${route.default-speed:8}") double defaultSpeed,
        @Value("${route.max-speed:25}") double maxSpeed,
        @Value("${route.max-altitude:500}") double maxAltitude
    ) {
        this.routeMapper = routeMapper;
        this.waypointMapper = waypointMapper;
        this.simulationMapper = simulationMapper;
        this.simulationCacheSeconds = simulationCacheSeconds <= 0 ? DEFAULT_CACHE_SECONDS : simulationCacheSeconds;
        this.defaultSpeed = defaultSpeed <= 0 ? 8.0 : defaultSpeed;
        this.maxSpeed = Math.max(maxSpeed, MIN_SPEED);
        this.maxAltitude = Math.max(maxAltitude, MIN_ALTITUDE);
    }

    public List<RouteEntity> list(String projectId, String type) {
        LambdaQueryWrapper<RouteEntity> wrapper = new LambdaQueryWrapper<>();
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq(RouteEntity::getProjectId, projectId);
        }
        if (type != null && !type.isBlank()) {
            wrapper.eq(RouteEntity::getType, type);
        }
        wrapper.orderByDesc(RouteEntity::getCreatedAt);
        return routeMapper.selectList(wrapper);
    }

    @Transactional
    public RouteEntity create(RouteDtos.CreateRouteRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Route name is required", null);
        }
        RouteEntity route = new RouteEntity();
        route.setName(request.name().trim());
        route.setType(trimToNull(request.type()));
        route.setProjectId(trimToNull(request.projectId()));
        route.setDescription(trimToNull(request.description()));
        routeMapper.insert(route);
        return route;
    }

    public RouteEntity get(Long id) {
        RouteEntity route = routeMapper.selectById(id);
        if (route == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Route not found", String.valueOf(id));
        }
        return route;
    }

    public List<RouteWaypoint> listWaypoints(Long routeId) {
        get(routeId);
        return waypointMapper.selectList(
            new LambdaQueryWrapper<RouteWaypoint>()
                .eq(RouteWaypoint::getRouteId, routeId)
                .orderByAsc(RouteWaypoint::getIdx)
        );
    }

    @Transactional
    public List<RouteWaypoint> addWaypoints(Long routeId, RouteDtos.CreateWaypointsRequest request) {
        get(routeId);
        if (request == null || request.waypoints() == null || request.waypoints().isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoints are required", null);
        }
        long count = waypointMapper.selectCount(
            new LambdaQueryWrapper<RouteWaypoint>().eq(RouteWaypoint::getRouteId, routeId)
        );
        int startIndex = (int) count;
        List<RouteWaypoint> saved = new ArrayList<>();
        int index = 0;
        for (RouteDtos.WaypointRequest waypoint : request.waypoints()) {
            validateWaypoint(waypoint);
            RouteWaypoint entity = new RouteWaypoint();
            entity.setRouteId(routeId);
            entity.setIdx(startIndex + index + 1);
            entity.setLatitude(waypoint.latitude());
            entity.setLongitude(waypoint.longitude());
            entity.setAltitude(waypoint.altitude());
            entity.setSpeed(waypoint.speed());
            entity.setAction(trimToNull(waypoint.action()));
            waypointMapper.insert(entity);
            saved.add(entity);
            index += 1;
        }
        return saved;
    }

    @Transactional
    public RouteSimulation simulate(Long routeId, RouteDtos.SimulationRequest request) {
        get(routeId);
        SimulationPolicy policy = SimulationPolicy.from(request == null ? null : request.policy());
        RouteSimulation cached = latestSimulationInternal(routeId);
        if (policy.useCache() && isCacheValid(cached)) {
            return cached;
        }
        if (policy.cacheOnly()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Simulation cache not found", String.valueOf(routeId));
        }
        List<RouteWaypoint> waypoints = listWaypoints(routeId);
        if (waypoints.size() < 2) {
            throw new ApiException(ErrorCode.INVALID_STATE, "At least two waypoints required", String.valueOf(waypoints.size()));
        }
        SimulationSnapshot snapshot = computeSimulation(waypoints);
        RouteSimulation simulation = new RouteSimulation();
        simulation.setRouteId(routeId);
        simulation.setTotalDistance(snapshot.totalDistanceKm());
        simulation.setTotalTime(snapshot.totalTimeMinutes());
        simulation.setBatteryUsage(snapshot.batteryUsage());
        simulation.setRiskScore(snapshot.riskScore());
        simulation.setRiskLevel(snapshot.riskLevel());
        simulationMapper.insert(simulation);
        return simulation;
    }

    public RouteSimulation latestSimulation(Long routeId) {
        get(routeId);
        return latestSimulationInternal(routeId);
    }

    public RouteDtos.ReportResponse report(Long routeId) {
        RouteEntity route = get(routeId);
        RouteSimulation simulation = latestSimulationInternal(routeId);
        List<RouteWaypoint> waypoints = listWaypoints(routeId);
        return RouteDtos.ReportResponse.from(route, simulation, waypoints);
    }

    private RouteSimulation latestSimulationInternal(Long routeId) {
        Page<RouteSimulation> page = new Page<>(1, 1);
        simulationMapper.selectPage(
            page,
            new LambdaQueryWrapper<RouteSimulation>()
                .eq(RouteSimulation::getRouteId, routeId)
                .orderByDesc(RouteSimulation::getCreatedAt)
        );
        return page.getRecords().isEmpty() ? null : page.getRecords().get(0);
    }

    private boolean isCacheValid(RouteSimulation simulation) {
        if (simulation == null || simulation.getCreatedAt() == null) {
            return false;
        }
        Instant threshold = Instant.now().minusSeconds(simulationCacheSeconds);
        return simulation.getCreatedAt().isAfter(threshold);
    }

    private SimulationSnapshot computeSimulation(List<RouteWaypoint> waypoints) {
        double totalDistanceMeters = 0.0;
        double totalTimeSeconds = 0.0;
        double maxAltitudeSeen = 0.0;
        double maxSpeedSeen = 0.0;
        for (int i = 0; i < waypoints.size(); i++) {
            RouteWaypoint current = waypoints.get(i);
            if (current.getAltitude() != null) {
                maxAltitudeSeen = Math.max(maxAltitudeSeen, current.getAltitude());
            }
            if (current.getSpeed() != null) {
                maxSpeedSeen = Math.max(maxSpeedSeen, current.getSpeed());
            }
            if (i == waypoints.size() - 1) {
                break;
            }
            RouteWaypoint next = waypoints.get(i + 1);
            double distance = haversineMeters(current.getLatitude(), current.getLongitude(), next.getLatitude(), next.getLongitude());
            double speed = current.getSpeed() == null ? defaultSpeed : current.getSpeed();
            speed = Math.max(speed, MIN_SPEED);
            totalDistanceMeters += distance;
            totalTimeSeconds += distance / speed;
        }
        double totalDistanceKm = round(totalDistanceMeters / 1000.0, 2);
        double totalTimeMinutes = round(totalTimeSeconds / 60.0, 2);
        int batteryUsage = (int) Math.min(100, Math.round(totalTimeMinutes * BATTERY_USAGE_PER_MINUTE));
        RiskSnapshot risk = evaluateRisk(waypoints.size(), totalDistanceKm, maxAltitudeSeen, maxSpeedSeen, batteryUsage);
        return new SimulationSnapshot(totalDistanceKm, totalTimeMinutes, batteryUsage, risk.score(), risk.level());
    }

    private RiskSnapshot evaluateRisk(int waypointCount, double totalDistanceKm, double maxAltitudeSeen, double maxSpeedSeen, int batteryUsage) {
        int score = 0;
        if (totalDistanceKm > 10) {
            score += 20;
        } else if (totalDistanceKm > 5) {
            score += 10;
        }
        if (waypointCount > 50) {
            score += 10;
        } else if (waypointCount > 20) {
            score += 5;
        }
        if (maxAltitudeSeen > 300) {
            score += 30;
        } else if (maxAltitudeSeen > 120) {
            score += 20;
        }
        if (maxSpeedSeen > 25) {
            score += 20;
        } else if (maxSpeedSeen > 15) {
            score += 10;
        }
        if (batteryUsage > 70) {
            score += 15;
        } else if (batteryUsage > 50) {
            score += 8;
        }
        if (score > 100) {
            score = 100;
        }
        String level = score >= 60 ? "HIGH" : score >= 30 ? "MEDIUM" : "LOW";
        return new RiskSnapshot(score, level);
    }

    private void validateWaypoint(RouteDtos.WaypointRequest waypoint) {
        if (waypoint == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Waypoint is required", null);
        }
        if (waypoint.latitude() == null || waypoint.longitude() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Latitude/Longitude is required", null);
        }
        if (waypoint.latitude() < MIN_LATITUDE || waypoint.latitude() > MAX_LATITUDE) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Latitude out of range", String.valueOf(waypoint.latitude()));
        }
        if (waypoint.longitude() < MIN_LONGITUDE || waypoint.longitude() > MAX_LONGITUDE) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Longitude out of range", String.valueOf(waypoint.longitude()));
        }
        if (waypoint.altitude() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Altitude is required", null);
        }
        if (waypoint.altitude() < MIN_ALTITUDE || waypoint.altitude() > maxAltitude) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Altitude out of range", String.valueOf(waypoint.altitude()));
        }
        if (waypoint.speed() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Speed is required", null);
        }
        if (waypoint.speed() < MIN_SPEED || waypoint.speed() > maxSpeed) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Speed out of range", String.valueOf(waypoint.speed()));
        }
        if (waypoint.action() != null && !waypoint.action().isBlank()) {
            String action = waypoint.action().trim().toLowerCase();
            if (!ActionCatalog.isAllowed(action)) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Action not supported", waypoint.action());
            }
        }
    }

    private double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double latRad1 = Math.toRadians(lat1);
        double latRad2 = Math.toRadians(lat2);
        double deltaLat = Math.toRadians(lat2 - lat1);
        double deltaLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
            + Math.cos(latRad1) * Math.cos(latRad2)
            * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }

    private double round(double value, int scale) {
        double factor = Math.pow(10, scale);
        return Math.round(value * factor) / factor;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record SimulationSnapshot(
        Double totalDistanceKm,
        Double totalTimeMinutes,
        Integer batteryUsage,
        Integer riskScore,
        String riskLevel
    ) {}

    private record RiskSnapshot(int score, String level) {}

    private enum SimulationPolicy {
        DEFAULT,
        CACHE,
        CACHE_ONLY,
        FORCE;

        static SimulationPolicy from(String policy) {
            if (policy == null || policy.isBlank()) {
                return DEFAULT;
            }
            String normalized = policy.trim().toUpperCase();
            for (SimulationPolicy item : SimulationPolicy.values()) {
                if (item.name().equals(normalized)) {
                    return item;
                }
            }
            return DEFAULT;
        }

        boolean useCache() {
            return this == DEFAULT || this == CACHE || this == CACHE_ONLY;
        }

        boolean cacheOnly() {
            return this == CACHE_ONLY;
        }
    }

    private static final class ActionCatalog {
        private static final List<String> ACTIONS = List.of(
            "none",
            "hover",
            "photo",
            "video",
            "scan",
            "return",
            "land"
        );

        private static boolean isAllowed(String action) {
            return ACTIONS.contains(Objects.requireNonNull(action));
        }
    }
}
