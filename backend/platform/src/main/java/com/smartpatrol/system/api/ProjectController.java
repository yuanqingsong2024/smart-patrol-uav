package com.smartpatrol.system.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import com.smartpatrol.system.application.ProjectService;
import com.smartpatrol.system.domain.Project;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(name = "page", required = false) Long page,
        @RequestParam(name = "size", required = false) Long size,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "orgId", required = false) Long orgId,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Long resolvedOrgId = orgId == null ? orgScope : orgId;
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<SystemProjectDtos.ProjectResponse> response = PageResponse.from(
                projectService.page(p, s, status, resolvedOrgId, keyword).convert(SystemProjectDtos.ProjectResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<SystemProjectDtos.ProjectResponse> projects = projectService.list(status, resolvedOrgId, keyword).stream()
            .map(SystemProjectDtos.ProjectResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(projects);
    }

    @GetMapping("/{id}")
    public ApiResponse<SystemProjectDtos.ProjectResponse> get(
        @PathVariable Long id,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Project project = projectService.get(id);
        assertOrgScope(project.getOrgId(), orgScope);
        return ApiResponse.ok(SystemProjectDtos.ProjectResponse.from(project));
    }

    @PostMapping
    @SaCheckPermission("project.manage")
    public ApiResponse<SystemProjectDtos.ProjectResponse> create(
        @Valid @RequestBody SystemProjectDtos.CreateProjectRequest request,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Long resolvedOrgId = request.orgId() == null ? orgScope : request.orgId();
        SystemProjectDtos.CreateProjectRequest resolved = new SystemProjectDtos.CreateProjectRequest(
            request.name(),
            request.status(),
            resolvedOrgId
        );
        Project project = projectService.create(resolved);
        return ApiResponse.ok(SystemProjectDtos.ProjectResponse.from(project));
    }

    @PostMapping("/{id}")
    @SaCheckPermission("project.manage")
    public ApiResponse<SystemProjectDtos.ProjectResponse> update(
        @PathVariable Long id,
        @RequestBody SystemProjectDtos.UpdateProjectRequest request,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Long resolvedOrgId = request == null || request.orgId() == null ? orgScope : request.orgId();
        SystemProjectDtos.UpdateProjectRequest resolved = request == null
            ? null
            : new SystemProjectDtos.UpdateProjectRequest(
                request.name(),
                request.status(),
                resolvedOrgId
            );
        Project project = projectService.update(id, resolved);
        assertOrgScope(project.getOrgId(), orgScope);
        return ApiResponse.ok(SystemProjectDtos.ProjectResponse.from(project));
    }

    @PostMapping("/{id}/delete")
    @SaCheckPermission("project.manage")
    public ApiResponse<Void> delete(
        @PathVariable Long id,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Project project = projectService.get(id);
        assertOrgScope(project.getOrgId(), orgScope);
        projectService.delete(id);
        return ApiResponse.ok(null);
    }

    private void assertOrgScope(Long orgId, Long orgScope) {
        if (orgScope == null || orgId == null) {
            return;
        }
        if (!orgScope.equals(orgId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "org scope mismatch", orgId);
        }
    }
}
