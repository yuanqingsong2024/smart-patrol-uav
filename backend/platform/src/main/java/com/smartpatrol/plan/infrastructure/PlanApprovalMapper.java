package com.smartpatrol.plan.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.plan.domain.PlanApproval;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlanApprovalMapper extends BaseMapper<PlanApproval> {
}
