package com.smartpatrol.task.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("task_stream_heartbeat")
public class StreamHeartbeat extends BaseEntity {
    @TableField("task_id")
    private Long taskId;

    @TableField("stream_type")
    private String streamType;

    @TableField("latency_ms")
    private Integer latencyMs;

    private Boolean stutter;

    @TableField("recorded_at")
    private Instant recordedAt;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getStreamType() {
        return streamType;
    }

    public void setStreamType(String streamType) {
        this.streamType = streamType;
    }

    public Integer getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Integer latencyMs) {
        this.latencyMs = latencyMs;
    }

    public Boolean getStutter() {
        return stutter;
    }

    public void setStutter(Boolean stutter) {
        this.stutter = stutter;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
