package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_flight_area_drone_location")
public class MqttFlightAreaDroneLocation extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("area_id")
    private String areaId;

    @TableField("area_distance")
    private Double areaDistance;

    @TableField("is_in_area")
    private Boolean isInArea;

    @TableField("reported_at")
    private Instant reportedAt;

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public String getAreaId() {
        return areaId;
    }

    public void setAreaId(String areaId) {
        this.areaId = areaId;
    }

    public Double getAreaDistance() {
        return areaDistance;
    }

    public void setAreaDistance(Double areaDistance) {
        this.areaDistance = areaDistance;
    }

    public Boolean getIsInArea() {
        return isInArea;
    }

    public void setIsInArea(Boolean isInArea) {
        this.isInArea = isInArea;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
