package com.smartpatrol.personnel.api;

import com.smartpatrol.personnel.application.PilotFlightService;
import com.smartpatrol.personnel.domain.PilotFlightRecord;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pilots")
public class PilotFlightController {
    private final PilotFlightService pilotFlightService;

    public PilotFlightController(PilotFlightService pilotFlightService) {
        this.pilotFlightService = pilotFlightService;
    }

    @PostMapping("/{id}/flight-records")
    public ApiResponse<PilotFlightDtos.FlightRecordResponse> addFlightRecord(
        @PathVariable Long id,
        @Valid @RequestBody PilotFlightDtos.FlightRecordRequest request
    ) {
        PilotFlightRecord record = pilotFlightService.addFlightRecord(id, request);
        return ApiResponse.ok(PilotFlightDtos.FlightRecordResponse.from(record));
    }

    @GetMapping("/{id}/flight-records")
    public ApiResponse<PageResponse<PilotFlightDtos.FlightRecordResponse>> flightRecords(
        @PathVariable Long id,
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) Instant startAt,
        @RequestParam(required = false) Instant endAt
    ) {
        long p = page == null ? PageQuery.defaultQuery().page() : page;
        long s = size == null ? PageQuery.defaultQuery().size() : size;
        PageResponse<PilotFlightDtos.FlightRecordResponse> response = PageResponse.from(
            pilotFlightService.pageFlightRecords(id, p, s, startAt, endAt).convert(PilotFlightDtos.FlightRecordResponse::from)
        );
        return ApiResponse.ok(response);
    }

    @GetMapping("/{id}/stats")
    public ApiResponse<PilotFlightDtos.PilotStatsResponse> stats(
        @PathVariable Long id,
        @RequestParam(required = false) Instant startAt,
        @RequestParam(required = false) Instant endAt
    ) {
        return ApiResponse.ok(pilotFlightService.stats(id, startAt, endAt));
    }
}
