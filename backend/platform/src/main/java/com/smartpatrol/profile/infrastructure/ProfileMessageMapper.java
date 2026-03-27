package com.smartpatrol.profile.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.profile.domain.ProfileMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProfileMessageMapper extends BaseMapper<ProfileMessage> {
}
