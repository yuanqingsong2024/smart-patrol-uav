package com.smartpatrol.route.api;

import com.smartpatrol.route.application.RouteService;
import com.smartpatrol.route.domain.RouteEntity;
import com.smartpatrol.route.domain.RouteSimulation;
import com.smartpatrol.route.domain.RouteWaypoint;
import com.smartpatrol.shared.api.ApiResponse;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routes")
public class RouteController {
    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @GetMapping
    public ApiResponse<List<RouteDtos.RouteResponse>> list(
        @RequestParam(required = false) String projectId,
        @RequestParam(required = false) String type
    ) {
        List<RouteDtos.RouteResponse> routes = routeService.list(projectId, type).stream()
            .map(RouteDtos.RouteResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(routes);
    }

    @PostMapping
    public ApiResponse<RouteDtos.RouteResponse> create(@RequestBody RouteDtos.CreateRouteRequest request) {
        RouteEntity route = routeService.create(request);
        return ApiResponse.ok(RouteDtos.RouteResponse.from(route));
    }

    @GetMapping("/{id}")
    public ApiResponse<RouteDtos.RouteResponse> get(@PathVariable Long id) {
        RouteEntity route = routeService.get(id);
        return ApiResponse.ok(RouteDtos.RouteResponse.from(route));
    }

    @GetMapping("/{id}/waypoints")
    public ApiResponse<List<RouteDtos.WaypointResponse>> waypoints(@PathVariable Long id) {
        List<RouteDtos.WaypointResponse> waypoints = routeService.listWaypoints(id).stream()
            .map(RouteDtos.WaypointResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(waypoints);
    }

    @PostMapping("/{id}/waypoints")
    public ApiResponse<List<RouteDtos.WaypointResponse>> addWaypoints(
        @PathVariable Long id,
        @RequestBody RouteDtos.CreateWaypointsRequest request
    ) {
        List<RouteDtos.WaypointResponse> waypoints = routeService.addWaypoints(id, request).stream()
            .map(RouteDtos.WaypointResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(waypoints);
    }

    @PostMapping("/{id}/simulate")
    public ApiResponse<RouteDtos.SimulationResponse> simulate(
        @PathVariable Long id,
        @RequestBody(required = false) RouteDtos.SimulationRequest request
    ) {
        RouteSimulation simulation = routeService.simulate(id, request);
        return ApiResponse.ok(RouteDtos.SimulationResponse.from(simulation));
    }

    @GetMapping("/{id}/simulation/latest")
    public ApiResponse<RouteDtos.SimulationResponse> latest(@PathVariable Long id) {
        RouteSimulation simulation = routeService.latestSimulation(id);
        return ApiResponse.ok(simulation == null ? null : RouteDtos.SimulationResponse.from(simulation));
    }

    @GetMapping("/{id}/report")
    public ApiResponse<RouteDtos.ReportResponse> report(@PathVariable Long id) {
        return ApiResponse.ok(routeService.report(id));
    }
}
