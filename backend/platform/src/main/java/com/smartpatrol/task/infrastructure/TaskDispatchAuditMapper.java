package com.smartpatrol.task.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.task.domain.TaskDispatchAudit;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TaskDispatchAuditMapper extends BaseMapper<TaskDispatchAudit> {
}
