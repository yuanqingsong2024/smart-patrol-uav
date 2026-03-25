package com.smartpatrol.task.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("task_command_audit")
public class TaskCommandAudit extends BaseEntity {
    @TableField("task_id")
    private Long taskId;

    private String command;

    private String note;

    private String status;

    @TableField("commanded_at")
    private Instant commandedAt;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCommandedAt() {
        return commandedAt;
    }

    public void setCommandedAt(Instant commandedAt) {
        this.commandedAt = commandedAt;
    }
}
