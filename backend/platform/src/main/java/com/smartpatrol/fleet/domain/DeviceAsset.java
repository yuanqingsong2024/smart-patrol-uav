package com.smartpatrol.fleet.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("fleet_device_asset")
public class DeviceAsset extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("device_sn")
    private String deviceSn;

    @TableField("device_role")
    private String deviceRole;

    private String domain;

    @TableField("product_type")
    private Integer productType;

    @TableField("product_sub_type")
    private Integer productSubType;

    @TableField("channel_index")
    private String channelIndex;

    @TableField("thing_version")
    private String thingVersion;

    @TableField("device_secret")
    private String deviceSecret;

    private String nonce;

    @TableField("last_seen_at")
    private Instant lastSeenAt;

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

    public String getDeviceRole() {
        return deviceRole;
    }

    public void setDeviceRole(String deviceRole) {
        this.deviceRole = deviceRole;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public Integer getProductType() {
        return productType;
    }

    public void setProductType(Integer productType) {
        this.productType = productType;
    }

    public Integer getProductSubType() {
        return productSubType;
    }

    public void setProductSubType(Integer productSubType) {
        this.productSubType = productSubType;
    }

    public String getChannelIndex() {
        return channelIndex;
    }

    public void setChannelIndex(String channelIndex) {
        this.channelIndex = channelIndex;
    }

    public String getThingVersion() {
        return thingVersion;
    }

    public void setThingVersion(String thingVersion) {
        this.thingVersion = thingVersion;
    }

    public String getDeviceSecret() {
        return deviceSecret;
    }

    public void setDeviceSecret(String deviceSecret) {
        this.deviceSecret = deviceSecret;
    }

    public String getNonce() {
        return nonce;
    }

    public void setNonce(String nonce) {
        this.nonce = nonce;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }
}
