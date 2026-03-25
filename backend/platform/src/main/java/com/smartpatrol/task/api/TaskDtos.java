package com.smartpatrol.task.api;

import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskStatus;
import java.time.Instant;

public class TaskDtos {
    public record TaskResponse(
        Long id,
        String name,
        TaskStatus status,
        Long planId,
        Long deviceId,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static TaskResponse from(Task task) {
            return new TaskResponse(
                task.getId(),
                task.getName(),
                task.getStatus(),
                task.getPlanId(),
                task.getDeviceId(),
                task.getStartedAt(),
                task.getCompletedAt(),
                task.getCreatedAt(),
                task.getUpdatedAt()
            );
        }
    }
}
