package com.smartpatrol.profile.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.profile.domain.ProfileUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProfileUserMapper extends BaseMapper<ProfileUser> {
}
