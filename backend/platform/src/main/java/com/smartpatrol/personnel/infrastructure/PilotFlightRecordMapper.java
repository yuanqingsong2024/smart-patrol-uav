package com.smartpatrol.personnel.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.personnel.domain.PilotFlightRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PilotFlightRecordMapper extends BaseMapper<PilotFlightRecord> {
}
