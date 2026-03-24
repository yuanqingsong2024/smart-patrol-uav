package com.smartpatrol.personnel.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("personnel_pilot_assignment")
public class PilotAssignment extends BaseEntity {
    @TableField("pilot_id")
    private Long pilotId;

    @TableField("task_id")
    private Long taskId;

    @TableField("device_id")
    private Long deviceId;

    @TableField("start_at")
    private Instant startAt;

    @TableField("end_at")
    private Instant endAt;

    private PilotAssignmentStatus status = PilotAssignmentStatus.ASSIGNED;

    public Long getPilotId() {
        return pilotId;
    }

    public void setPilotId(Long pilotId) {
        this.pilotId = pilotId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public void setStartAt(Instant startAt) {
        this.startAt = startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public void setEndAt(Instant endAt) {
        this.endAt = endAt;
    }

    public PilotAssignmentStatus getStatus() {
        return status;
    }

    public void setStatus(PilotAssignmentStatus status) {
        this.status = status;
    }
}
