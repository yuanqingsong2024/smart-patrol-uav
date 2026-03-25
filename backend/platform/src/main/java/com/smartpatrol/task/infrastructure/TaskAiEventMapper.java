package com.smartpatrol.task.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.task.domain.TaskAiEvent;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TaskAiEventMapper extends BaseMapper<TaskAiEvent> {
}
