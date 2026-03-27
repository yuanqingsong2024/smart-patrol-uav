package com.smartpatrol.fleet.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum DeviceStatus implements IEnum<String> {
    ONLINE,
    OFFLINE,
    MAINTENANCE;

    @Override
    public String getValue() {
        return name();
    }
}
