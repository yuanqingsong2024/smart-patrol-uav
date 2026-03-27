package com.smartpatrol.algorithm.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.algorithm.domain.AlgorithmInstance;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AlgorithmInstanceMapper extends BaseMapper<AlgorithmInstance> {
}
