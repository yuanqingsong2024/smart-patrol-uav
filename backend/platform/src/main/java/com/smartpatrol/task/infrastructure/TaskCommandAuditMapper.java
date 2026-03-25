package com.smartpatrol.task.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.task.domain.TaskCommandAudit;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TaskCommandAuditMapper extends BaseMapper<TaskCommandAudit> {
}
