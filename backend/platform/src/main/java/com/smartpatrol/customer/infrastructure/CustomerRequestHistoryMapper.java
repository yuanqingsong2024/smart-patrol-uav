package com.smartpatrol.customer.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.customer.domain.CustomerRequestHistory;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustomerRequestHistoryMapper extends BaseMapper<CustomerRequestHistory> {
}
