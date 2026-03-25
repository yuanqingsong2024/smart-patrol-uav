package com.smartpatrol.dock.application;

import com.smartpatrol.dock.api.MultiDockDtos;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.infrastructure.TaskMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MultiDockService {
    private final TaskMapper taskMapper;
    private final TaskWebSocketBroadcaster broadcaster;
    private final int maxActiveTasksPerDock;

    private final Map<Long, DockState> dockStates = new ConcurrentHashMap<>();
    private final Map<Long, Long> dockAssignments = new ConcurrentHashMap<>();

    public MultiDockService(
        TaskMapper taskMapper,
        TaskWebSocketBroadcaster broadcaster,
        @Value("${dock.max-active-tasks:2}") int maxActiveTasksPerDock
    ) {
        this.taskMapper = taskMapper;
        this.broadcaster = broadcaster;
        this.maxActiveTasksPerDock = Math.max(maxActiveTasksPerDock, 1);
    }

    public List<MultiDockDtos.DockStatusSummary> listDockStatuses() {
        return dockStates.values().stream()
            .sorted(Comparator.comparing(state -> state.dockId))
            .map(state -> new MultiDockDtos.DockStatusSummary(
                state.dockId,
                state.name,
                state.status,
                state.availableSlots,
                state.activeTasks,
                state.lastHeartbeatAt
            ))
            .collect(Collectors.toList());
    }

    public MultiDockDtos.DockAssignmentResponse assignDock(MultiDockDtos.DockAssignmentRequest request) {
        if (request == null || request.taskId() == null || request.dockId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "taskId and dockId required", null);
        }
        Task task = taskMapper.selectById(request.taskId());
        if (task == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Task not found", String.valueOf(request.taskId()));
        }
        DockState state = dockStates.computeIfAbsent(request.dockId(), id -> DockState.defaultState(id));
        if (!"ONLINE".equals(state.status) && !Boolean.TRUE.equals(request.force())) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Dock is not online", state.status);
        }
        if (state.activeTasks >= maxActiveTasksPerDock && !Boolean.TRUE.equals(request.force())) {
            throw new ApiException(ErrorCode.CONFLICT, "Dock capacity exceeded", String.valueOf(state.activeTasks));
        }
        dockAssignments.put(task.getId(), request.dockId());
        state.activeTasks += 1;
        state.availableSlots = Math.max(0, maxActiveTasksPerDock - state.activeTasks);
        broadcaster.broadcast("dock.assign", Map.of(
            "taskId", task.getId(),
            "dockId", request.dockId(),
            "status", "ASSIGNED",
            "timestamp", Instant.now().toString()
        ));
        return new MultiDockDtos.DockAssignmentResponse(task.getId(), request.dockId(), "ASSIGNED", Instant.now());
    }

    public MultiDockDtos.DockScheduleResponse schedule(MultiDockDtos.DockScheduleRequest request) {
        if (request == null || request.taskId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "taskId is required", null);
        }
        Task task = taskMapper.selectById(request.taskId());
        if (task == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Task not found", String.valueOf(request.taskId()));
        }
        List<DockState> candidates = selectCandidates(request.candidateDockIds());
        if (candidates.isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "No available docks", null);
        }
        DockState selected = candidates.get(0);
        dockAssignments.put(task.getId(), selected.dockId);
        selected.activeTasks += 1;
        selected.availableSlots = Math.max(0, maxActiveTasksPerDock - selected.activeTasks);
        broadcaster.broadcast("dock.assign", Map.of(
            "taskId", task.getId(),
            "dockId", selected.dockId,
            "status", "SCHEDULED",
            "timestamp", Instant.now().toString()
        ));
        return new MultiDockDtos.DockScheduleResponse(
            task.getId(),
            selected.dockId,
            normalizePolicy(request.policy()),
            "SCHEDULED",
            Instant.now()
        );
    }

    public void updateDockStatus(Long dockId, String name, String status, Integer activeTasks, Instant heartbeatAt) {
        DockState state = dockStates.computeIfAbsent(dockId, DockState::defaultState);
        state.name = name == null ? state.name : name;
        state.status = status == null ? state.status : status.toUpperCase();
        if (activeTasks != null) {
            state.activeTasks = Math.max(activeTasks, 0);
        }
        state.availableSlots = Math.max(0, maxActiveTasksPerDock - state.activeTasks);
        state.lastHeartbeatAt = heartbeatAt == null ? Instant.now() : heartbeatAt;
    }

    private List<DockState> selectCandidates(List<Long> candidateDockIds) {
        List<DockState> candidates = new ArrayList<>();
        if (candidateDockIds == null || candidateDockIds.isEmpty()) {
            candidates.addAll(dockStates.values());
        } else {
            for (Long dockId : candidateDockIds) {
                DockState state = dockStates.computeIfAbsent(dockId, DockState::defaultState);
                candidates.add(state);
            }
        }
        candidates.removeIf(state -> !"ONLINE".equals(state.status));
        candidates.sort(Comparator.comparingInt(state -> state.activeTasks));
        return candidates;
    }

    private String normalizePolicy(String policy) {
        if (policy == null || policy.isBlank()) {
            return "least-load";
        }
        String value = policy.trim().toLowerCase();
        return switch (value) {
            case "least-load", "random" -> value;
            default -> "least-load";
        };
    }

    private static class DockState {
        private final Long dockId;
        private String name;
        private String status;
        private int availableSlots;
        private int activeTasks;
        private Instant lastHeartbeatAt;

        private DockState(Long dockId, String name, String status, int availableSlots, int activeTasks, Instant lastHeartbeatAt) {
            this.dockId = dockId;
            this.name = name;
            this.status = status;
            this.availableSlots = availableSlots;
            this.activeTasks = activeTasks;
            this.lastHeartbeatAt = lastHeartbeatAt;
        }

        private static DockState defaultState(Long dockId) {
            return new DockState(dockId, "Dock-" + dockId, "OFFLINE", 0, 0, Instant.now());
        }
    }
}
