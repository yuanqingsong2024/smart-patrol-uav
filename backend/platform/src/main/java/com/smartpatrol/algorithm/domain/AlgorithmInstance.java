package com.smartpatrol.algorithm.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;

@TableName("algorithm_instance")
public class AlgorithmInstance extends BaseEntity {
    @TableField("library_id")
    private Long libraryId;

    private String name;

    private AlgorithmInstanceStatus status = AlgorithmInstanceStatus.STOPPED;

    @TableField("project_id")
    private String projectId;

    @TableField("region_id")
    private String regionId;

    @TableField("config_params")
    private String configParams;

    @TableField("traffic_percent")
    private Integer trafficPercent;

    private String version;

    @TableField("last_version")
    private String lastVersion;

    public Long getLibraryId() {
        return libraryId;
    }

    public void setLibraryId(Long libraryId) {
        this.libraryId = libraryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AlgorithmInstanceStatus getStatus() {
        return status;
    }

    public void setStatus(AlgorithmInstanceStatus status) {
        this.status = status;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getRegionId() {
        return regionId;
    }

    public void setRegionId(String regionId) {
        this.regionId = regionId;
    }

    public String getConfigParams() {
        return configParams;
    }

    public void setConfigParams(String configParams) {
        this.configParams = configParams;
    }

    public Integer getTrafficPercent() {
        return trafficPercent;
    }

    public void setTrafficPercent(Integer trafficPercent) {
        this.trafficPercent = trafficPercent;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getLastVersion() {
        return lastVersion;
    }

    public void setLastVersion(String lastVersion) {
        this.lastVersion = lastVersion;
    }
}
