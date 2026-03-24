package com.smartpatrol.personnel.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.personnel.api.PilotDtos;
import com.smartpatrol.personnel.domain.Pilot;
import com.smartpatrol.personnel.domain.PilotAssignment;
import com.smartpatrol.personnel.domain.PilotAssignmentStatus;
import com.smartpatrol.personnel.domain.PilotLicenseStatus;
import com.smartpatrol.personnel.domain.PilotStatus;
import com.smartpatrol.personnel.infrastructure.PilotAssignmentMapper;
import com.smartpatrol.personnel.infrastructure.PilotMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PilotService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final PilotMapper pilotMapper;
    private final PilotAssignmentMapper assignmentMapper;

    public PilotService(
        PilotMapper pilotMapper,
        PilotAssignmentMapper assignmentMapper
    ) {
        this.pilotMapper = pilotMapper;
        this.assignmentMapper = assignmentMapper;
    }

    public Page<Pilot> page(long page, long size, String status, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<Pilot> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<Pilot> wrapper = buildPilotQuery(status, keyword);
        wrapper.orderByDesc(Pilot::getCreatedAt);
        pilotMapper.selectPage(result, wrapper);
        return result;
    }

    public List<Pilot> list(String status, String keyword) {
        LambdaQueryWrapper<Pilot> wrapper = buildPilotQuery(status, keyword);
        wrapper.orderByDesc(Pilot::getCreatedAt);
        return pilotMapper.selectList(wrapper);
    }

    public Pilot get(Long id) {
        Pilot pilot = pilotMapper.selectById(id);
        if (pilot == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "pilot not found", id);
        }
        refreshLicenseStatus(pilot);
        return pilot;
    }

    @Transactional
    public Pilot create(PilotDtos.CreatePilotRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        Pilot pilot = new Pilot();
        pilot.setName(request.name());
        pilot.setStatus(parseStatus(request.status()));
        pilot.setLicenseNo(request.licenseNo());
        pilot.setLicenseType(request.licenseType());
        pilot.setValidFrom(request.validFrom());
        pilot.setValidTo(request.validTo());
        pilot.setLicenseStatus(parseLicenseStatus(request.licenseStatus()));
        refreshLicenseStatus(pilot);
        pilotMapper.insert(pilot);
        return pilot;
    }

    @Transactional
    public Pilot update(Long id, PilotDtos.UpdatePilotRequest request) {
        Pilot pilot = get(id);
        if (request.name() != null) {
            pilot.setName(request.name());
        }
        if (request.status() != null) {
            pilot.setStatus(parseStatus(request.status()));
        }
        if (request.licenseNo() != null) {
            pilot.setLicenseNo(request.licenseNo());
        }
        if (request.licenseType() != null) {
            pilot.setLicenseType(request.licenseType());
        }
        if (request.validFrom() != null) {
            pilot.setValidFrom(request.validFrom());
        }
        if (request.validTo() != null) {
            pilot.setValidTo(request.validTo());
        }
        if (request.licenseStatus() != null) {
            pilot.setLicenseStatus(parseLicenseStatus(request.licenseStatus()));
        }
        refreshLicenseStatus(pilot);
        pilotMapper.updateById(pilot);
        return pilot;
    }

    @Transactional
    public void delete(Long id) {
        Pilot pilot = get(id);
        pilotMapper.deleteById(pilot.getId());
    }

    @Transactional
    public PilotAssignment assign(Long pilotId, PilotDtos.AssignmentRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        Pilot pilot = get(pilotId);
        ensureLicenseValid(pilot);
        validateAssignmentTime(request.startAt(), request.endAt());
        validateAssignmentConflict(pilotId, request.startAt(), request.endAt());
        validateDeviceAssignmentConflict(request.deviceId(), request.startAt(), request.endAt());
        validateTaskAssignmentConflict(request.taskId());
        PilotAssignment assignment = new PilotAssignment();
        assignment.setPilotId(pilotId);
        assignment.setTaskId(request.taskId());
        assignment.setDeviceId(request.deviceId());
        assignment.setStartAt(request.startAt());
        assignment.setEndAt(request.endAt());
        assignment.setStatus(PilotAssignmentStatus.ASSIGNED);
        assignmentMapper.insert(assignment);
        if (pilot.getStatus() != PilotStatus.AVAILABLE) {
            pilot.setStatus(PilotStatus.ASSIGNED);
            pilotMapper.updateById(pilot);
        }
        return assignment;
    }

    public List<PilotAssignment> listAssignments(Long pilotId, String status) {
        LambdaQueryWrapper<PilotAssignment> wrapper = new LambdaQueryWrapper<>();
        if (pilotId != null) {
            wrapper.eq(PilotAssignment::getPilotId, pilotId);
        }
        if (status != null && !status.isBlank()) {
            PilotAssignmentStatus resolved = parseAssignmentStatus(status);
            if (resolved != null) {
                wrapper.eq(PilotAssignment::getStatus, resolved);
            }
        }
        wrapper.orderByDesc(PilotAssignment::getStartAt);
        return assignmentMapper.selectList(wrapper);
    }

    private LambdaQueryWrapper<Pilot> buildPilotQuery(String status, String keyword) {
        LambdaQueryWrapper<Pilot> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            PilotStatus resolved = parseStatus(status);
            if (resolved != null) {
                wrapper.eq(Pilot::getStatus, resolved);
            }
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query.like(Pilot::getName, trimmed).or().like(Pilot::getLicenseNo, trimmed));
        }
        return wrapper;
    }

    private void validateAssignmentTime(Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "startAt/endAt required", null);
        }
        if (!startAt.isBefore(endAt)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "startAt must be before endAt", null);
        }
    }

    private void validateAssignmentConflict(Long pilotId, Instant startAt, Instant endAt) {
        LambdaQueryWrapper<PilotAssignment> wrapper = new LambdaQueryWrapper<PilotAssignment>()
            .eq(PilotAssignment::getPilotId, pilotId)
            .eq(PilotAssignment::getStatus, PilotAssignmentStatus.ASSIGNED)
            .and(query -> query
                .lt(PilotAssignment::getStartAt, endAt)
                .and(inner -> inner.isNull(PilotAssignment::getEndAt)
                    .or()
                    .gt(PilotAssignment::getEndAt, startAt))
            );
        PilotAssignment conflict = assignmentMapper.selectOne(wrapper.last("limit 1"));
        if (conflict != null) {
            throw new ApiException(ErrorCode.CONFLICT, "pilot assignment conflict", conflict.getId());
        }
    }

    private void validateDeviceAssignmentConflict(Long deviceId, Instant startAt, Instant endAt) {
        if (deviceId == null) {
            return;
        }
        LambdaQueryWrapper<PilotAssignment> wrapper = new LambdaQueryWrapper<PilotAssignment>()
            .eq(PilotAssignment::getDeviceId, deviceId)
            .eq(PilotAssignment::getStatus, PilotAssignmentStatus.ASSIGNED)
            .and(query -> query
                .lt(PilotAssignment::getStartAt, endAt)
                .and(inner -> inner.isNull(PilotAssignment::getEndAt)
                    .or()
                    .gt(PilotAssignment::getEndAt, startAt))
            );
        PilotAssignment conflict = assignmentMapper.selectOne(wrapper.last("limit 1"));
        if (conflict != null) {
            throw new ApiException(ErrorCode.CONFLICT, "device assignment conflict", conflict.getId());
        }
    }

    private void validateTaskAssignmentConflict(Long taskId) {
        if (taskId == null) {
            return;
        }
        PilotAssignment conflict = assignmentMapper.selectOne(
            new LambdaQueryWrapper<PilotAssignment>()
                .eq(PilotAssignment::getTaskId, taskId)
                .eq(PilotAssignment::getStatus, PilotAssignmentStatus.ASSIGNED)
                .last("limit 1")
        );
        if (conflict != null) {
            throw new ApiException(ErrorCode.CONFLICT, "task already assigned", conflict.getId());
        }
    }

    private void ensureLicenseValid(Pilot pilot) {
        refreshLicenseStatus(pilot);
        if (pilot.getLicenseStatus() == PilotLicenseStatus.EXPIRED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "license expired", pilot.getId());
        }
        if (pilot.getLicenseStatus() == PilotLicenseStatus.SUSPENDED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "license suspended", pilot.getId());
        }
    }

    private void refreshLicenseStatus(Pilot pilot) {
        if (pilot == null) {
            return;
        }
        PilotLicenseStatus current = pilot.getLicenseStatus();
        if (current == PilotLicenseStatus.SUSPENDED) {
            return;
        }
        Instant validTo = pilot.getValidTo();
        if (validTo != null && validTo.isBefore(Instant.now())) {
            pilot.setLicenseStatus(PilotLicenseStatus.EXPIRED);
        } else if (current == null || current == PilotLicenseStatus.EXPIRED) {
            pilot.setLicenseStatus(PilotLicenseStatus.VALID);
        }
    }

    private PilotStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return PilotStatus.AVAILABLE;
        }
        try {
            return PilotStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid pilot status", status);
        }
    }

    private PilotLicenseStatus parseLicenseStatus(String status) {
        if (status == null || status.isBlank()) {
            return PilotLicenseStatus.VALID;
        }
        try {
            return PilotLicenseStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid license status", status);
        }
    }

    private PilotAssignmentStatus parseAssignmentStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PilotAssignmentStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid assignment status", status);
        }
    }

}
