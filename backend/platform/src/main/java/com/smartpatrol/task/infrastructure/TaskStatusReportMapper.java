package com.smartpatrol.task.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.task.domain.TaskStatusReport;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TaskStatusReportMapper extends BaseMapper<TaskStatusReport> {
}
