package com.smartpatrol.task.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.task.domain.TaskStatusAudit;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TaskStatusAuditMapper extends BaseMapper<TaskStatusAudit> {
}
