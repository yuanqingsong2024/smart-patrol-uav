package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttDebugAudit;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttDebugAuditMapper extends BaseMapper<MqttDebugAudit> {
}
