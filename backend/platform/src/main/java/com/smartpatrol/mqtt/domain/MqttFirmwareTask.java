package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_firmware_task")
public class MqttFirmwareTask extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    private String tid;

    private String bid;

    private String status;

    private Integer result;

    @TableField("progress_percent")
    private Integer progressPercent;

    @TableField("step_key")
    private String stepKey;

    private String payload;

    private String output;

    @TableField("rollback_payload")
    private String rollbackPayload;

    @TableField("rollback_tid")
    private String rollbackTid;

    @TableField("rollback_status")
    private String rollbackStatus;

    @TableField("rollback_at")
    private Instant rollbackAt;

    @TableField("reported_at")
    private Instant reportedAt;

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public String getTid() {
        return tid;
    }

    public void setTid(String tid) {
        this.tid = tid;
    }

    public String getBid() {
        return bid;
    }

    public void setBid(String bid) {
        this.bid = bid;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getResult() {
        return result;
    }

    public void setResult(Integer result) {
        this.result = result;
    }

    public Integer getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(Integer progressPercent) {
        this.progressPercent = progressPercent;
    }

    public String getStepKey() {
        return stepKey;
    }

    public void setStepKey(String stepKey) {
        this.stepKey = stepKey;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }

    public String getRollbackPayload() {
        return rollbackPayload;
    }

    public void setRollbackPayload(String rollbackPayload) {
        this.rollbackPayload = rollbackPayload;
    }

    public String getRollbackTid() {
        return rollbackTid;
    }

    public void setRollbackTid(String rollbackTid) {
        this.rollbackTid = rollbackTid;
    }

    public String getRollbackStatus() {
        return rollbackStatus;
    }

    public void setRollbackStatus(String rollbackStatus) {
        this.rollbackStatus = rollbackStatus;
    }

    public Instant getRollbackAt() {
        return rollbackAt;
    }

    public void setRollbackAt(Instant rollbackAt) {
        this.rollbackAt = rollbackAt;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
