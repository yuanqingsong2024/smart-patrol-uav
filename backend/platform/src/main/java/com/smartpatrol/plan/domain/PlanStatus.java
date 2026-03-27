package com.smartpatrol.plan.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum PlanStatus implements IEnum<String> {
    DRAFT,
    SUBMITTED,
    APPROVED,
    REJECTED;

    @Override
    public String getValue() {
        return name();
    }
}
