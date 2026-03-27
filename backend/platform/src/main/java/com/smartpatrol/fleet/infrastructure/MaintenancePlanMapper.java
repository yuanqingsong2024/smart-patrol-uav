package com.smartpatrol.fleet.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.fleet.domain.MaintenancePlan;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MaintenancePlanMapper extends BaseMapper<MaintenancePlan> {
}
