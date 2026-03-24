package com.smartpatrol.system.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import com.smartpatrol.system.application.SystemUserService;
import com.smartpatrol.system.domain.SystemUser;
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
@RequestMapping("/api/users")
public class SystemUserController {
    private final SystemUserService userService;

    public SystemUserController(SystemUserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Long orgId,
        @RequestParam(required = false) String keyword,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Long resolvedOrgId = orgId == null ? orgScope : orgId;
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<SystemUserDtos.UserResponse> response = PageResponse.from(
                userService.page(p, s, status, resolvedOrgId, keyword).convert(SystemUserDtos.UserResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<SystemUserDtos.UserResponse> users = userService.list(status, resolvedOrgId, keyword).stream()
            .map(SystemUserDtos.UserResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(users);
    }

    @GetMapping("/{id}")
    public ApiResponse<SystemUserDtos.UserResponse> get(
        @PathVariable Long id,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        SystemUser user = userService.get(id);
        assertOrgScope(user.getOrgId(), orgScope);
        return ApiResponse.ok(SystemUserDtos.UserResponse.from(user));
    }

    @PostMapping
    @SaCheckPermission("user.manage")
    public ApiResponse<SystemUserDtos.UserResponse> create(
        @Valid @RequestBody SystemUserDtos.CreateUserRequest request,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Long resolvedOrgId = request.orgId() == null ? orgScope : request.orgId();
        SystemUserDtos.CreateUserRequest resolved = new SystemUserDtos.CreateUserRequest(
            request.name(),
            resolvedOrgId,
            request.status(),
            request.email(),
            request.phone()
        );
        SystemUser user = userService.create(resolved);
        return ApiResponse.ok(SystemUserDtos.UserResponse.from(user));
    }

    @PostMapping("/{id}")
    @SaCheckPermission("user.manage")
    public ApiResponse<SystemUserDtos.UserResponse> update(
        @PathVariable Long id,
        @RequestBody SystemUserDtos.UpdateUserRequest request,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        Long resolvedOrgId = request == null || request.orgId() == null ? orgScope : request.orgId();
        SystemUserDtos.UpdateUserRequest resolved = request == null
            ? null
            : new SystemUserDtos.UpdateUserRequest(
                request.name(),
                resolvedOrgId,
                request.status(),
                request.email(),
                request.phone()
        );
        SystemUser user = userService.update(id, resolved);
        assertOrgScope(user.getOrgId(), orgScope);
        return ApiResponse.ok(SystemUserDtos.UserResponse.from(user));
    }

    @PostMapping("/{id}/disable")
    @SaCheckPermission("user.manage")
    public ApiResponse<SystemUserDtos.UserResponse> disable(
        @PathVariable Long id,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        SystemUser user = userService.disable(id);
        assertOrgScope(user.getOrgId(), orgScope);
        return ApiResponse.ok(SystemUserDtos.UserResponse.from(user));
    }

    @PostMapping("/{id}/delete")
    @SaCheckPermission("user.manage")
    public ApiResponse<Void> delete(
        @PathVariable Long id,
        @RequestHeader(value = "X-Org-Id", required = false) Long orgScope
    ) {
        SystemUser user = userService.get(id);
        assertOrgScope(user.getOrgId(), orgScope);
        userService.delete(id);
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
