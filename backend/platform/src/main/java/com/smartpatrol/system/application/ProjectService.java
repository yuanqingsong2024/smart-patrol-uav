package com.smartpatrol.system.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.system.api.SystemProjectDtos;
import com.smartpatrol.system.domain.Organization;
import com.smartpatrol.system.domain.Project;
import com.smartpatrol.system.domain.ProjectStatus;
import com.smartpatrol.system.infrastructure.OrganizationMapper;
import com.smartpatrol.system.infrastructure.ProjectMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final ProjectMapper projectMapper;
    private final OrganizationMapper organizationMapper;

    public ProjectService(ProjectMapper projectMapper, OrganizationMapper organizationMapper) {
        this.projectMapper = projectMapper;
        this.organizationMapper = organizationMapper;
    }

    public Page<Project> page(long page, long size, String status, Long orgId, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<Project> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<Project> wrapper = buildQuery(status, orgId, keyword);
        wrapper.orderByDesc(Project::getCreatedAt);
        projectMapper.selectPage(result, wrapper);
        return result;
    }

    public List<Project> list(String status, Long orgId, String keyword) {
        LambdaQueryWrapper<Project> wrapper = buildQuery(status, orgId, keyword);
        wrapper.orderByDesc(Project::getCreatedAt);
        return projectMapper.selectList(wrapper);
    }

    public Project get(Long id) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "project not found", id);
        }
        return project;
    }

    @Transactional
    public Project create(SystemProjectDtos.CreateProjectRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        ensureNameAvailable(request.name(), null);
        Project project = new Project();
        project.setName(request.name());
        project.setStatus(parseStatus(request.status()));
        if (request.orgId() != null) {
            Organization org = organizationMapper.selectById(request.orgId());
            if (org == null) {
                throw new ApiException(ErrorCode.NOT_FOUND, "organization not found", request.orgId());
            }
            project.setOrgId(org.getId());
        }
        projectMapper.insert(project);
        return project;
    }

    @Transactional
    public Project update(Long id, SystemProjectDtos.UpdateProjectRequest request) {
        Project project = get(id);
        if (request == null) {
            return project;
        }
        if (request.name() != null && !request.name().isBlank()) {
            ensureNameAvailable(request.name(), id);
            project.setName(request.name());
        }
        if (request.status() != null) {
            project.setStatus(parseStatus(request.status()));
        }
        if (request.orgId() != null) {
            Organization org = organizationMapper.selectById(request.orgId());
            if (org == null) {
                throw new ApiException(ErrorCode.NOT_FOUND, "organization not found", request.orgId());
            }
            project.setOrgId(org.getId());
        }
        projectMapper.updateById(project);
        return project;
    }

    @Transactional
    public void delete(Long id) {
        Project project = get(id);
        projectMapper.deleteById(project.getId());
    }

    private LambdaQueryWrapper<Project> buildQuery(String status, Long orgId, String keyword) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(Project::getStatus, parseStatus(status));
        }
        if (orgId != null) {
            wrapper.eq(Project::getOrgId, orgId);
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query.like(Project::getName, trimmed));
        }
        return wrapper;
    }

    private ProjectStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return ProjectStatus.ACTIVE;
        }
        try {
            return ProjectStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid project status", status);
        }
    }

    private void ensureNameAvailable(String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "name required", null);
        }
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<Project>()
            .eq(Project::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(Project::getId, excludeId);
        }
        Project existing = projectMapper.selectOne(wrapper.last("limit 1"));
        if (existing != null) {
            throw new ApiException(ErrorCode.CONFLICT, "project name exists", name);
        }
    }
}
