package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttLogDownloadAudit;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttLogDownloadAuditMapper extends BaseMapper<MqttLogDownloadAudit> {
}
