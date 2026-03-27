package com.smartpatrol.algorithm.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceHealth;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AlgorithmInstanceHealthMapper extends BaseMapper<AlgorithmInstanceHealth> {
}
