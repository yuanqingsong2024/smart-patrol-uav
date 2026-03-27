package com.smartpatrol.report.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.report.domain.ReportInspection;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ReportInspectionMapper extends BaseMapper<ReportInspection> {
}
