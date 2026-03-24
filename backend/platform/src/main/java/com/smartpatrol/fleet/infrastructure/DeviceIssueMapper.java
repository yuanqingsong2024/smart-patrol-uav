package com.smartpatrol.fleet.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.fleet.domain.DeviceIssue;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeviceIssueMapper extends BaseMapper<DeviceIssue> {
}
