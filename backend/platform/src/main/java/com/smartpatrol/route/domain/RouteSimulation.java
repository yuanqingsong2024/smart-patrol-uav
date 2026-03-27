package com.smartpatrol.route.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;

@TableName("route_simulation")
public class RouteSimulation extends BaseEntity {
    @TableField("route_id")
    private Long routeId;

    @TableField("total_distance")
    private Double totalDistance;

    @TableField("total_time")
    private Double totalTime;

    @TableField("battery_usage")
    private Integer batteryUsage;

    @TableField("risk_score")
    private Integer riskScore;

    @TableField("risk_level")
    private String riskLevel;

    public Long getRouteId() {
        return routeId;
    }

    public void setRouteId(Long routeId) {
        this.routeId = routeId;
    }

    public Double getTotalDistance() {
        return totalDistance;
    }

    public void setTotalDistance(Double totalDistance) {
        this.totalDistance = totalDistance;
    }

    public Double getTotalTime() {
        return totalTime;
    }

    public void setTotalTime(Double totalTime) {
        this.totalTime = totalTime;
    }

    public Integer getBatteryUsage() {
        return batteryUsage;
    }

    public void setBatteryUsage(Integer batteryUsage) {
        this.batteryUsage = batteryUsage;
    }

    public Integer getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(Integer riskScore) {
        this.riskScore = riskScore;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }
}
