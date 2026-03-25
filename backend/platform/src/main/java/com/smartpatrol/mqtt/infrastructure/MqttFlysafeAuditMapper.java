package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttFlysafeAudit;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttFlysafeAuditMapper extends BaseMapper<MqttFlysafeAudit> {
}
