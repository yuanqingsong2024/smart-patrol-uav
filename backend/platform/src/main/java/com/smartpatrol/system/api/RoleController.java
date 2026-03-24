package com.smartpatrol.system.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import com.smartpatrol.system.application.RoleService;
import com.smartpatrol.system.application.SystemPermissionTemplates;
import com.smartpatrol.system.domain.Role;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roles")
public class RoleController {
    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String keyword
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<SystemRoleDtos.RoleResponse> response = PageResponse.from(
                roleService.page(p, s, keyword).convert(SystemRoleDtos.RoleResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<SystemRoleDtos.RoleResponse> roles = roleService.list(keyword).stream()
            .map(SystemRoleDtos.RoleResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(roles);
    }

    @GetMapping("/{id}")
    public ApiResponse<SystemRoleDtos.RoleResponse> get(@PathVariable Long id) {
        Role role = roleService.get(id);
        return ApiResponse.ok(SystemRoleDtos.RoleResponse.from(role));
    }

    @GetMapping("/templates")
    public ApiResponse<List<SystemRoleDtos.RoleTemplateResponse>> templates() {
        List<SystemRoleDtos.RoleTemplateResponse> templates = SystemPermissionTemplates.templates().stream()
            .map(template -> new SystemRoleDtos.RoleTemplateResponse(
                template.code(),
                template.name(),
                template.permissions(),
                template.inherits()
            ))
            .collect(Collectors.toList());
        return ApiResponse.ok(templates);
    }

    @PostMapping
    @SaCheckPermission("role.manage")
    public ApiResponse<SystemRoleDtos.RoleResponse> create(@Valid @RequestBody SystemRoleDtos.CreateRoleRequest request) {
        Role role = roleService.create(request);
        return ApiResponse.ok(SystemRoleDtos.RoleResponse.from(role));
    }

    @PostMapping("/{id}")
    @SaCheckPermission("role.manage")
    public ApiResponse<SystemRoleDtos.RoleResponse> update(
        @PathVariable Long id,
        @RequestBody SystemRoleDtos.UpdateRoleRequest request
    ) {
        Role role = roleService.update(id, request);
        return ApiResponse.ok(SystemRoleDtos.RoleResponse.from(role));
    }

    @PostMapping("/{id}/delete")
    @SaCheckPermission("role.manage")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return ApiResponse.ok(null);
    }
}
