package com.smartpatrol.task.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("task_status_report")
public class TaskStatusReport extends BaseEntity {
    @TableField("task_id")
    private Long taskId;

    private String source;

    @TableField("source_status")
    private String sourceStatus;

    @TableField("mapped_status")
    private String mappedStatus;

    private String stage;

    private String message;

    @TableField("reported_at")
    private Instant reportedAt;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getSourceStatus() {
        return sourceStatus;
    }

    public void setSourceStatus(String sourceStatus) {
        this.sourceStatus = sourceStatus;
    }

    public String getMappedStatus() {
        return mappedStatus;
    }

    public void setMappedStatus(String mappedStatus) {
        this.mappedStatus = mappedStatus;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
