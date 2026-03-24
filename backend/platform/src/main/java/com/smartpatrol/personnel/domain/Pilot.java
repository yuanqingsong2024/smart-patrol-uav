package com.smartpatrol.personnel.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("personnel_pilot")
public class Pilot extends BaseEntity {
    private String name;

    private PilotStatus status = PilotStatus.AVAILABLE;

    @TableField("license_no")
    private String licenseNo;

    @TableField("license_type")
    private String licenseType;

    @TableField("license_status")
    private PilotLicenseStatus licenseStatus = PilotLicenseStatus.VALID;

    @TableField("valid_from")
    private Instant validFrom;

    @TableField("valid_to")
    private Instant validTo;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public PilotStatus getStatus() {
        return status;
    }

    public void setStatus(PilotStatus status) {
        this.status = status;
    }

    public String getLicenseNo() {
        return licenseNo;
    }

    public void setLicenseNo(String licenseNo) {
        this.licenseNo = licenseNo;
    }

    public String getLicenseType() {
        return licenseType;
    }

    public void setLicenseType(String licenseType) {
        this.licenseType = licenseType;
    }

    public PilotLicenseStatus getLicenseStatus() {
        return licenseStatus;
    }

    public void setLicenseStatus(PilotLicenseStatus licenseStatus) {
        this.licenseStatus = licenseStatus;
    }

    public Instant getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(Instant validFrom) {
        this.validFrom = validFrom;
    }

    public Instant getValidTo() {
        return validTo;
    }

    public void setValidTo(Instant validTo) {
        this.validTo = validTo;
    }
}
