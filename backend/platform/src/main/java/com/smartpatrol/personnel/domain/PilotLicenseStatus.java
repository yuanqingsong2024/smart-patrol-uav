package com.smartpatrol.personnel.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum PilotLicenseStatus implements IEnum<String> {
    VALID,
    EXPIRED,
    SUSPENDED;

    @Override
    public String getValue() {
        return name();
    }
}
