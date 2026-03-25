package com.smartpatrol.task.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.task.domain.StreamHeartbeat;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StreamHeartbeatMapper extends BaseMapper<StreamHeartbeat> {
}
