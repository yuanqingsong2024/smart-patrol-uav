package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.DockService;
import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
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
@RequestMapping("/api/docks")
public class DockController {
    private final DockService dockService;

    public DockController(DockService dockService) {
        this.dockService = dockService;
    }

    @GetMapping
    public ApiResponse<List<DockDtos.DockResponse>> list(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String keyword
    ) {
        List<DockDtos.DockResponse> docks = dockService.list(status, keyword).stream()
            .map(DockDtos.DockResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(docks);
    }

    @GetMapping("/{id}")
    public ApiResponse<DockDtos.DockResponse> get(@PathVariable Long id) {
        DockSite dock = dockService.get(id);
        return ApiResponse.ok(DockDtos.DockResponse.from(dock));
    }

    @PostMapping
    public ApiResponse<DockDtos.DockResponse> create(@Valid @RequestBody DockDtos.CreateDockRequest request) {
        DockSite dock = dockService.create(request);
        return ApiResponse.ok(DockDtos.DockResponse.from(dock));
    }

    @PostMapping("/{id}")
    public ApiResponse<DockDtos.DockResponse> update(
        @PathVariable Long id,
        @RequestBody DockDtos.UpdateDockRequest request
    ) {
        DockSite dock = dockService.update(id, request);
        return ApiResponse.ok(DockDtos.DockResponse.from(dock));
    }

    @PostMapping("/{id}/delete")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dockService.delete(id);
        return ApiResponse.ok(null);
    }
}
