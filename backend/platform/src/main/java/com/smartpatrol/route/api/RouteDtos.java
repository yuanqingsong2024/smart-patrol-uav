package com.smartpatrol.route.api;

import com.smartpatrol.route.domain.RouteEntity;
import com.smartpatrol.route.domain.RouteSimulation;
import com.smartpatrol.route.domain.RouteWaypoint;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

public class RouteDtos {
    public record CreateRouteRequest(
        @NotBlank String name,
        String type,
        String projectId,
        String description
    ) {}

    public record RouteResponse(
        Long id,
        String name,
        String type,
        String projectId,
        String description,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static RouteResponse from(RouteEntity entity) {
            return new RouteResponse(
                entity.getId(),
                entity.getName(),
                entity.getType(),
                entity.getProjectId(),
                entity.getDescription(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
            );
        }
    }

    public record WaypointRequest(
        Double latitude,
        Double longitude,
        Double altitude,
        Double speed,
        String action
    ) {}

    public record CreateWaypointsRequest(
        List<WaypointRequest> waypoints
    ) {}

    public record WaypointResponse(
        Long id,
        Long routeId,
        Integer idx,
        Double latitude,
        Double longitude,
        Double altitude,
        Double speed,
        String action
    ) {
        public static WaypointResponse from(RouteWaypoint waypoint) {
            return new WaypointResponse(
                waypoint.getId(),
                waypoint.getRouteId(),
                waypoint.getIdx(),
                waypoint.getLatitude(),
                waypoint.getLongitude(),
                waypoint.getAltitude(),
                waypoint.getSpeed(),
                waypoint.getAction()
            );
        }
    }

    public record SimulationRequest(
        String policy
    ) {}

    public record SimulationResponse(
        Long routeId,
        Double totalDistance,
        Double totalTime,
        Integer batteryUsage,
        Integer riskScore,
        String riskLevel,
        Instant createdAt
    ) {
        public static SimulationResponse from(RouteSimulation simulation) {
            return new SimulationResponse(
                simulation.getRouteId(),
                simulation.getTotalDistance(),
                simulation.getTotalTime(),
                simulation.getBatteryUsage(),
                simulation.getRiskScore(),
                simulation.getRiskLevel(),
                simulation.getCreatedAt()
            );
        }
    }

    public record ReportResponse(
        RouteResponse route,
        SimulationResponse simulation,
        List<WaypointResponse> waypoints
    ) {
        public static ReportResponse from(RouteEntity route, RouteSimulation simulation, List<RouteWaypoint> waypoints) {
            return new ReportResponse(
                RouteResponse.from(route),
                simulation == null ? null : SimulationResponse.from(simulation),
                waypoints.stream().map(WaypointResponse::from).collect(Collectors.toList())
            );
        }
    }
}
