package com.smartpatrol.plan.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.plan.domain.PlanSchedule;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlanScheduleMapper extends BaseMapper<PlanSchedule> {
}
