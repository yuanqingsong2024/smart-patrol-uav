package com.smartpatrol.system.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.system.api.SystemRoleDtos;
import com.smartpatrol.system.domain.Role;
import com.smartpatrol.system.infrastructure.RoleMapper;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final RoleMapper roleMapper;

    public RoleService(RoleMapper roleMapper) {
        this.roleMapper = roleMapper;
    }

    public Page<Role> page(long page, long size, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<Role> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<Role> wrapper = buildQuery(keyword);
        wrapper.orderByDesc(Role::getCreatedAt);
        roleMapper.selectPage(result, wrapper);
        return result;
    }

    public List<Role> list(String keyword) {
        LambdaQueryWrapper<Role> wrapper = buildQuery(keyword);
        wrapper.orderByDesc(Role::getCreatedAt);
        return roleMapper.selectList(wrapper);
    }

    public Role get(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "role not found", id);
        }
        return role;
    }

    @Transactional
    public Role create(SystemRoleDtos.CreateRoleRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        ensureNameAvailable(request.name(), null);
        Role role = new Role();
        role.setName(request.name());
        role.setPermissions(joinPermissions(request.permissions()));
        roleMapper.insert(role);
        return role;
    }

    @Transactional
    public Role update(Long id, SystemRoleDtos.UpdateRoleRequest request) {
        Role role = get(id);
        if (request == null) {
            return role;
        }
        if (request.name() != null && !request.name().isBlank()) {
            ensureNameAvailable(request.name(), id);
            role.setName(request.name());
        }
        if (request.permissions() != null) {
            role.setPermissions(joinPermissions(request.permissions()));
        }
        roleMapper.updateById(role);
        return role;
    }

    @Transactional
    public void delete(Long id) {
        Role role = get(id);
        roleMapper.deleteById(role.getId());
    }

    private LambdaQueryWrapper<Role> buildQuery(String keyword) {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.like(Role::getName, trimmed);
        }
        return wrapper;
    }

    private void ensureNameAvailable(String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "name required", null);
        }
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<Role>()
            .eq(Role::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(Role::getId, excludeId);
        }
        Role existing = roleMapper.selectOne(wrapper.last("limit 1"));
        if (existing != null) {
            throw new ApiException(ErrorCode.CONFLICT, "role name exists", name);
        }
    }

    private String joinPermissions(List<String> permissions) {
        List<String> resolved = SystemPermissionTemplates.expand(permissions);
        if (resolved.isEmpty()) {
            return null;
        }
        return resolved.stream()
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .collect(Collectors.joining(","));
    }
}
