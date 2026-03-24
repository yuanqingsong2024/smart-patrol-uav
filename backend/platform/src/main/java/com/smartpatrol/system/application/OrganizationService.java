package com.smartpatrol.system.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.system.api.SystemProjectDtos;
import com.smartpatrol.system.domain.OrgStatus;
import com.smartpatrol.system.domain.Organization;
import com.smartpatrol.system.domain.Project;
import com.smartpatrol.system.domain.SystemUser;
import com.smartpatrol.system.infrastructure.OrganizationMapper;
import com.smartpatrol.system.infrastructure.ProjectMapper;
import com.smartpatrol.system.infrastructure.SystemUserMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final OrganizationMapper organizationMapper;
    private final ProjectMapper projectMapper;
    private final SystemUserMapper userMapper;

    public OrganizationService(
        OrganizationMapper organizationMapper,
        ProjectMapper projectMapper,
        SystemUserMapper userMapper
    ) {
        this.organizationMapper = organizationMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
    }

    public Page<Organization> page(long page, long size, String status, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<Organization> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<Organization> wrapper = buildQuery(status, keyword);
        wrapper.orderByDesc(Organization::getCreatedAt);
        organizationMapper.selectPage(result, wrapper);
        return result;
    }

    public List<Organization> list(String status, String keyword) {
        LambdaQueryWrapper<Organization> wrapper = buildQuery(status, keyword);
        wrapper.orderByDesc(Organization::getCreatedAt);
        return organizationMapper.selectList(wrapper);
    }

    public Organization get(Long id) {
        Organization org = organizationMapper.selectById(id);
        if (org == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "organization not found", id);
        }
        return org;
    }

    @Transactional
    public Organization create(SystemProjectDtos.CreateOrgRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        ensureNameAvailable(request.name(), null);
        Organization org = new Organization();
        org.setName(request.name());
        org.setStatus(parseStatus(request.status()));
        org.setParentId(request.parentId());
        organizationMapper.insert(org);
        return org;
    }

    @Transactional
    public Organization update(Long id, SystemProjectDtos.UpdateOrgRequest request) {
        Organization org = get(id);
        if (request == null) {
            return org;
        }
        if (request.name() != null && !request.name().isBlank()) {
            ensureNameAvailable(request.name(), id);
            org.setName(request.name());
        }
        if (request.status() != null) {
            org.setStatus(parseStatus(request.status()));
        }
        if (request.parentId() != null) {
            org.setParentId(request.parentId());
        }
        organizationMapper.updateById(org);
        return org;
    }

    @Transactional
    public void delete(Long id) {
        Organization org = get(id);
        long projectCount = projectMapper.selectCount(new LambdaQueryWrapper<Project>().eq(Project::getOrgId, id));
        if (projectCount > 0) {
            throw new ApiException(ErrorCode.CONFLICT, "organization has projects", id);
        }
        long userCount = userMapper.selectCount(new LambdaQueryWrapper<SystemUser>().eq(SystemUser::getOrgId, id));
        if (userCount > 0) {
            throw new ApiException(ErrorCode.CONFLICT, "organization has users", id);
        }
        organizationMapper.deleteById(org.getId());
    }

    private LambdaQueryWrapper<Organization> buildQuery(String status, String keyword) {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(Organization::getStatus, parseStatus(status));
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query.like(Organization::getName, trimmed));
        }
        return wrapper;
    }

    private OrgStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return OrgStatus.ACTIVE;
        }
        try {
            return OrgStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid org status", status);
        }
    }

    private void ensureNameAvailable(String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "name required", null);
        }
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<Organization>()
            .eq(Organization::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(Organization::getId, excludeId);
        }
        Organization existing = organizationMapper.selectOne(wrapper.last("limit 1"));
        if (existing != null) {
            throw new ApiException(ErrorCode.CONFLICT, "organization name exists", name);
        }
    }
}
