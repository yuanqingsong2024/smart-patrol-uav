package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_file_upload_progress")
public class MqttFileUploadProgress extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("device_sn")
    private String deviceSn;

    private Integer module;

    @TableField("object_key")
    private String objectKey;

    private String fingerprint;

    private Integer size;

    private Integer progress;

    private String status;

    private Integer result;

    @TableField("upload_rate")
    private Integer uploadRate;

    @TableField("finish_time")
    private Instant finishTime;

    @TableField("current_step")
    private Integer currentStep;

    @TableField("total_step")
    private Integer totalStep;

    private String tid;

    @TableField("reported_at")
    private Instant reportedAt;

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public String getDeviceSn() {
        return deviceSn;
    }

    public void setDeviceSn(String deviceSn) {
        this.deviceSn = deviceSn;
    }

    public Integer getModule() {
        return module;
    }

    public void setModule(Integer module) {
        this.module = module;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public String getFingerprint() {
        return fingerprint;
    }

    public void setFingerprint(String fingerprint) {
        this.fingerprint = fingerprint;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }

    public Integer getProgress() {
        return progress;
    }

    public void setProgress(Integer progress) {
        this.progress = progress;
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

    public Integer getUploadRate() {
        return uploadRate;
    }

    public void setUploadRate(Integer uploadRate) {
        this.uploadRate = uploadRate;
    }

    public Instant getFinishTime() {
        return finishTime;
    }

    public void setFinishTime(Instant finishTime) {
        this.finishTime = finishTime;
    }

    public Integer getCurrentStep() {
        return currentStep;
    }

    public void setCurrentStep(Integer currentStep) {
        this.currentStep = currentStep;
    }

    public Integer getTotalStep() {
        return totalStep;
    }

    public void setTotalStep(Integer totalStep) {
        this.totalStep = totalStep;
    }

    public String getTid() {
        return tid;
    }

    public void setTid(String tid) {
        this.tid = tid;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
