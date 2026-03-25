package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_debug_session")
public class MqttDebugSession extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    private String status;

    @TableField("opened_at")
    private Instant openedAt;

    @TableField("expires_at")
    private Instant expiresAt;

    @TableField("closed_at")
    private Instant closedAt;

    @TableField("last_tid")
    private String lastTid;

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public void setOpenedAt(Instant openedAt) {
        this.openedAt = openedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }

    public String getLastTid() {
        return lastTid;
    }

    public void setLastTid(String lastTid) {
        this.lastTid = lastTid;
    }
}
