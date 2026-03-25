package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_flysafe_license")
public class MqttFlysafeLicense extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("device_sn")
    private String deviceSn;

    @TableField("license_id")
    private Integer licenseId;

    private String name;

    @TableField("license_type")
    private Integer licenseType;

    @TableField("group_id")
    private Integer groupId;

    @TableField("user_id")
    private String userId;

    @TableField("begin_time")
    private Instant beginTime;

    @TableField("end_time")
    private Instant endTime;

    @TableField("user_only")
    private Boolean userOnly;

    private Boolean enabled;

    @TableField("device_model_domain")
    private Integer deviceModelDomain;

    private Boolean consistence;

    private String detail;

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

    public Integer getLicenseId() {
        return licenseId;
    }

    public void setLicenseId(Integer licenseId) {
        this.licenseId = licenseId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getLicenseType() {
        return licenseType;
    }

    public void setLicenseType(Integer licenseType) {
        this.licenseType = licenseType;
    }

    public Integer getGroupId() {
        return groupId;
    }

    public void setGroupId(Integer groupId) {
        this.groupId = groupId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Instant getBeginTime() {
        return beginTime;
    }

    public void setBeginTime(Instant beginTime) {
        this.beginTime = beginTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public void setEndTime(Instant endTime) {
        this.endTime = endTime;
    }

    public Boolean getUserOnly() {
        return userOnly;
    }

    public void setUserOnly(Boolean userOnly) {
        this.userOnly = userOnly;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Integer getDeviceModelDomain() {
        return deviceModelDomain;
    }

    public void setDeviceModelDomain(Integer deviceModelDomain) {
        this.deviceModelDomain = deviceModelDomain;
    }

    public Boolean getConsistence() {
        return consistence;
    }

    public void setConsistence(Boolean consistence) {
        this.consistence = consistence;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
