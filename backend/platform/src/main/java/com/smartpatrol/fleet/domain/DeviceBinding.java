package com.smartpatrol.fleet.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("fleet_device_binding")
public class DeviceBinding extends BaseEntity {
    @TableField("device_id")
    private Long deviceId;

    @TableField("dock_id")
    private Long dockId;

    private String status;

    @TableField("bound_at")
    private Instant boundAt;

    @TableField("unbound_at")
    private Instant unboundAt;

    private String note;

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public Long getDockId() {
        return dockId;
    }

    public void setDockId(Long dockId) {
        this.dockId = dockId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getBoundAt() {
        return boundAt;
    }

    public void setBoundAt(Instant boundAt) {
        this.boundAt = boundAt;
    }

    public Instant getUnboundAt() {
        return unboundAt;
    }

    public void setUnboundAt(Instant unboundAt) {
        this.unboundAt = unboundAt;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
