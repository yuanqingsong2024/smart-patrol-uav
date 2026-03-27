package com.smartpatrol.fleet.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.fleet.domain.MaintenanceRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MaintenanceRecordMapper extends BaseMapper<MaintenanceRecord> {
}
