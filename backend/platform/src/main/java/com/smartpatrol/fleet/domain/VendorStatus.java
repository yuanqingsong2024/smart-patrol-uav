package com.smartpatrol.fleet.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum VendorStatus implements IEnum<String> {
    ACTIVE,
    INACTIVE;

    @Override
    public String getValue() {
        return name();
    }
}
