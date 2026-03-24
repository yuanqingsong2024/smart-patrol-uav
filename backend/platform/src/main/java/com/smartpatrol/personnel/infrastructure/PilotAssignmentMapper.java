package com.smartpatrol.personnel.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.personnel.domain.PilotAssignment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PilotAssignmentMapper extends BaseMapper<PilotAssignment> {
}
