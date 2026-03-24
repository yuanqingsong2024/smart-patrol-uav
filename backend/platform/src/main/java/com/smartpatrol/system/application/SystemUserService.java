package com.smartpatrol.system.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.system.api.SystemUserDtos;
import com.smartpatrol.system.domain.Organization;
import com.smartpatrol.system.domain.SystemUser;
import com.smartpatrol.system.domain.UserStatus;
import com.smartpatrol.system.infrastructure.OrganizationMapper;
import com.smartpatrol.system.infrastructure.SystemUserMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemUserService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final SystemUserMapper userMapper;
    private final OrganizationMapper organizationMapper;

    public SystemUserService(SystemUserMapper userMapper, OrganizationMapper organizationMapper) {
        this.userMapper = userMapper;
        this.organizationMapper = organizationMapper;
    }

    public Page<SystemUser> page(long page, long size, String status, Long orgId, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<SystemUser> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<SystemUser> wrapper = buildQuery(status, orgId, keyword);
        wrapper.orderByDesc(SystemUser::getCreatedAt);
        userMapper.selectPage(result, wrapper);
        return result;
    }

    public List<SystemUser> list(String status, Long orgId, String keyword) {
        LambdaQueryWrapper<SystemUser> wrapper = buildQuery(status, orgId, keyword);
        wrapper.orderByDesc(SystemUser::getCreatedAt);
        return userMapper.selectList(wrapper);
    }

    public SystemUser get(Long id) {
        SystemUser user = userMapper.selectById(id);
        if (user == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "user not found", id);
        }
        return user;
    }

    @Transactional
    public SystemUser create(SystemUserDtos.CreateUserRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        ensureEmailAvailable(request.email(), null);
        SystemUser user = new SystemUser();
        user.setName(request.name());
        user.setStatus(parseStatus(request.status()));
        user.setEmail(request.email());
        user.setPhone(request.phone());
        if (request.orgId() != null) {
            Organization org = organizationMapper.selectById(request.orgId());
            if (org == null) {
                throw new ApiException(ErrorCode.NOT_FOUND, "organization not found", request.orgId());
            }
            user.setOrgId(org.getId());
        }
        userMapper.insert(user);
        return user;
    }

    @Transactional
    public SystemUser update(Long id, SystemUserDtos.UpdateUserRequest request) {
        SystemUser user = get(id);
        if (request == null) {
            return user;
        }
        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name());
        }
        if (request.status() != null) {
            user.setStatus(parseStatus(request.status()));
        }
        if (request.email() != null) {
            ensureEmailAvailable(request.email(), id);
            user.setEmail(request.email());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone());
        }
        if (request.orgId() != null) {
            Organization org = organizationMapper.selectById(request.orgId());
            if (org == null) {
                throw new ApiException(ErrorCode.NOT_FOUND, "organization not found", request.orgId());
            }
            user.setOrgId(org.getId());
        }
        userMapper.updateById(user);
        return user;
    }

    @Transactional
    public SystemUser disable(Long id) {
        SystemUser user = get(id);
        user.setStatus(UserStatus.DISABLED);
        userMapper.updateById(user);
        return user;
    }

    @Transactional
    public void delete(Long id) {
        SystemUser user = get(id);
        userMapper.deleteById(user.getId());
    }

    private LambdaQueryWrapper<SystemUser> buildQuery(String status, Long orgId, String keyword) {
        LambdaQueryWrapper<SystemUser> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(SystemUser::getStatus, parseStatus(status));
        }
        if (orgId != null) {
            wrapper.eq(SystemUser::getOrgId, orgId);
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query
                .like(SystemUser::getName, trimmed)
                .or()
                .like(SystemUser::getEmail, trimmed)
                .or()
                .like(SystemUser::getPhone, trimmed)
            );
        }
        return wrapper;
    }

    private UserStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return UserStatus.ENABLED;
        }
        try {
            return UserStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid user status", status);
        }
    }

    private void ensureEmailAvailable(String email, Long excludeId) {
        if (email == null || email.isBlank()) {
            return;
        }
        LambdaQueryWrapper<SystemUser> wrapper = new LambdaQueryWrapper<SystemUser>()
            .eq(SystemUser::getEmail, email.trim());
        if (excludeId != null) {
            wrapper.ne(SystemUser::getId, excludeId);
        }
        SystemUser existing = userMapper.selectOne(wrapper.last("limit 1"));
        if (existing != null) {
            throw new ApiException(ErrorCode.CONFLICT, "email already exists", email);
        }
    }
}
