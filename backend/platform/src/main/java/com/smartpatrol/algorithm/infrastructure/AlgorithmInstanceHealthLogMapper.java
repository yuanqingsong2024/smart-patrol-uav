package com.smartpatrol.algorithm.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceHealthLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AlgorithmInstanceHealthLogMapper extends BaseMapper<AlgorithmInstanceHealthLog> {
}
