package com.smartpatrol.algorithm.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;

@TableName("algorithm_library")
public class AlgorithmLibrary extends BaseEntity {
    private String name;

    private String vendor;

    private String version;

    private AlgorithmLibraryStatus status = AlgorithmLibraryStatus.ACTIVE;

    private String dependencies;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVendor() {
        return vendor;
    }

    public void setVendor(String vendor) {
        this.vendor = vendor;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public AlgorithmLibraryStatus getStatus() {
        return status;
    }

    public void setStatus(AlgorithmLibraryStatus status) {
        this.status = status;
    }

    public String getDependencies() {
        return dependencies;
    }

    public void setDependencies(String dependencies) {
        this.dependencies = dependencies;
    }
}
