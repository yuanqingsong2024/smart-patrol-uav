package com.smartpatrol.personnel.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.personnel.api.PilotFlightDtos;
import com.smartpatrol.personnel.domain.Pilot;
import com.smartpatrol.personnel.domain.PilotFlightRecord;
import com.smartpatrol.personnel.domain.PilotFlightResult;
import com.smartpatrol.personnel.infrastructure.PilotFlightRecordMapper;
import com.smartpatrol.personnel.infrastructure.PilotMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PilotFlightService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final PilotMapper pilotMapper;
    private final PilotFlightRecordMapper flightRecordMapper;

    public PilotFlightService(PilotMapper pilotMapper, PilotFlightRecordMapper flightRecordMapper) {
        this.pilotMapper = pilotMapper;
        this.flightRecordMapper = flightRecordMapper;
    }

    @Transactional
    public PilotFlightRecord addFlightRecord(Long pilotId, PilotFlightDtos.FlightRecordRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        requirePilot(pilotId);
        PilotFlightRecord record = new PilotFlightRecord();
        record.setPilotId(pilotId);
        record.setTaskId(request.taskId());
        record.setDeviceId(request.deviceId());
        record.setRouteId(request.routeId());
        record.setStartAt(request.startAt());
        record.setEndAt(request.endAt());
        Integer minutes = request.flightTimeMinutes();
        if (minutes == null) {
            minutes = calculateFlightMinutes(request.startAt(), request.endAt());
        }
        record.setFlightTimeMinutes(minutes);
        record.setFlightDistanceKm(request.flightDistanceKm());
        record.setResult(parseFlightResult(request.result()));
        flightRecordMapper.insert(record);
        return record;
    }

    public Page<PilotFlightRecord> pageFlightRecords(
        Long pilotId,
        long page,
        long size,
        Instant startAt,
        Instant endAt
    ) {
        requirePilot(pilotId);
        Page<PilotFlightRecord> result = new Page<>(page <= 0 ? 1 : page, size <= 0 ? DEFAULT_PAGE_SIZE : size);
        LambdaQueryWrapper<PilotFlightRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PilotFlightRecord::getPilotId, pilotId);
        if (startAt != null) {
            wrapper.ge(PilotFlightRecord::getStartAt, startAt);
        }
        if (endAt != null) {
            wrapper.le(PilotFlightRecord::getEndAt, endAt);
        }
        wrapper.orderByDesc(PilotFlightRecord::getStartAt);
        flightRecordMapper.selectPage(result, wrapper);
        return result;
    }

    public PilotFlightDtos.PilotStatsResponse stats(Long pilotId, Instant startAt, Instant endAt) {
        requirePilot(pilotId);
        LambdaQueryWrapper<PilotFlightRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PilotFlightRecord::getPilotId, pilotId);
        if (startAt != null) {
            wrapper.ge(PilotFlightRecord::getStartAt, startAt);
        }
        if (endAt != null) {
            wrapper.le(PilotFlightRecord::getEndAt, endAt);
        }
        List<PilotFlightRecord> records = flightRecordMapper.selectList(wrapper);
        long total = records.size();
        long completed = records.stream()
            .filter(record -> record.getResult() == PilotFlightResult.COMPLETED)
            .count();
        long flightTimeTotal = records.stream()
            .mapToLong(record -> {
                Integer minutes = record.getFlightTimeMinutes();
                if (minutes != null) {
                    return minutes;
                }
                return calculateFlightMinutes(record.getStartAt(), record.getEndAt());
            })
            .sum();
        double flightDistanceTotal = records.stream()
            .map(PilotFlightRecord::getFlightDistanceKm)
            .filter(Objects::nonNull)
            .mapToDouble(Double::doubleValue)
            .sum();
        double completionRate = total == 0 ? 0.0 : roundRatio((double) completed / (double) total);
        return new PilotFlightDtos.PilotStatsResponse(total, flightTimeTotal, roundDistance(flightDistanceTotal), completionRate);
    }

    private Pilot requirePilot(Long pilotId) {
        if (pilotId == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "pilotId required", null);
        }
        Pilot pilot = pilotMapper.selectById(pilotId);
        if (pilot == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "pilot not found", pilotId);
        }
        return pilot;
    }

    private PilotFlightResult parseFlightResult(String result) {
        if (result == null || result.isBlank()) {
            return PilotFlightResult.COMPLETED;
        }
        try {
            return PilotFlightResult.valueOf(result.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid flight result", result);
        }
    }

    private double roundDistance(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private double roundRatio(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private int calculateFlightMinutes(Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !startAt.isBefore(endAt)) {
            return 0;
        }
        long minutes = java.time.Duration.between(startAt, endAt).toMinutes();
        return (int) Math.max(minutes, 0);
    }
}
