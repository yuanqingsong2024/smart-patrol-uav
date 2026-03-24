package com.smartpatrol.personnel.api;

import com.smartpatrol.personnel.application.PilotService;
import com.smartpatrol.personnel.domain.Pilot;
import com.smartpatrol.personnel.domain.PilotAssignment;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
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
@RequestMapping("/api/pilots")
public class PilotController {
    private final PilotService pilotService;

    public PilotController(PilotService pilotService) {
        this.pilotService = pilotService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String keyword
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<PilotDtos.PilotResponse> response = PageResponse.from(
                pilotService.page(p, s, status, keyword).convert(PilotDtos.PilotResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<PilotDtos.PilotResponse> pilots = pilotService.list(status, keyword).stream()
            .map(PilotDtos.PilotResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(pilots);
    }

    @GetMapping("/{id}")
    public ApiResponse<PilotDtos.PilotResponse> get(@PathVariable Long id) {
        Pilot pilot = pilotService.get(id);
        return ApiResponse.ok(PilotDtos.PilotResponse.from(pilot));
    }

    @PostMapping
    public ApiResponse<PilotDtos.PilotResponse> create(@Valid @RequestBody PilotDtos.CreatePilotRequest request) {
        Pilot pilot = pilotService.create(request);
        return ApiResponse.ok(PilotDtos.PilotResponse.from(pilot));
    }

    @PostMapping("/{id}")
    public ApiResponse<PilotDtos.PilotResponse> update(
        @PathVariable Long id,
        @RequestBody PilotDtos.UpdatePilotRequest request
    ) {
        Pilot pilot = pilotService.update(id, request);
        return ApiResponse.ok(PilotDtos.PilotResponse.from(pilot));
    }

    @PostMapping("/{id}/delete")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        pilotService.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/assignments")
    public ApiResponse<PilotDtos.AssignmentResponse> assign(
        @PathVariable Long id,
        @Valid @RequestBody PilotDtos.AssignmentRequest request
    ) {
        PilotAssignment assignment = pilotService.assign(id, request);
        return ApiResponse.ok(PilotDtos.AssignmentResponse.from(assignment));
    }

    @GetMapping("/{id}/assignments")
    public ApiResponse<List<PilotDtos.AssignmentResponse>> assignments(
        @PathVariable Long id,
        @RequestParam(required = false) String status
    ) {
        List<PilotDtos.AssignmentResponse> assignments = pilotService.listAssignments(id, status).stream()
            .map(PilotDtos.AssignmentResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(assignments);
    }

}
