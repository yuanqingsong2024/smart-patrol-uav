package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_flysafe_version")
public class MqttFlysafeVersion extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("device_model_domain")
    private Integer deviceModelDomain;

    @TableField("version_hash")
    private String versionHash;

    @TableField("license_count")
    private Integer licenseCount;

    @TableField("reported_at")
    private Instant reportedAt;

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public Integer getDeviceModelDomain() {
        return deviceModelDomain;
    }

    public void setDeviceModelDomain(Integer deviceModelDomain) {
        this.deviceModelDomain = deviceModelDomain;
    }

    public String getVersionHash() {
        return versionHash;
    }

    public void setVersionHash(String versionHash) {
        this.versionHash = versionHash;
    }

    public Integer getLicenseCount() {
        return licenseCount;
    }

    public void setLicenseCount(Integer licenseCount) {
        this.licenseCount = licenseCount;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
