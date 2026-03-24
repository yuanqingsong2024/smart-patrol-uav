package com.smartpatrol.system.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import com.smartpatrol.system.application.OrganizationService;
import com.smartpatrol.system.domain.Organization;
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
@RequestMapping("/api/orgs")
public class OrganizationController {
    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(name = "page", required = false) Long page,
        @RequestParam(name = "size", required = false) Long size,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "keyword", required = false) String keyword
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<SystemProjectDtos.OrgResponse> response = PageResponse.from(
                organizationService.page(p, s, status, keyword).convert(SystemProjectDtos.OrgResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<SystemProjectDtos.OrgResponse> orgs = organizationService.list(status, keyword).stream()
            .map(SystemProjectDtos.OrgResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(orgs);
    }

    @GetMapping("/{id}")
    public ApiResponse<SystemProjectDtos.OrgResponse> get(@PathVariable Long id) {
        Organization org = organizationService.get(id);
        return ApiResponse.ok(SystemProjectDtos.OrgResponse.from(org));
    }

    @PostMapping
    @SaCheckPermission("org.manage")
    public ApiResponse<SystemProjectDtos.OrgResponse> create(@Valid @RequestBody SystemProjectDtos.CreateOrgRequest request) {
        Organization org = organizationService.create(request);
        return ApiResponse.ok(SystemProjectDtos.OrgResponse.from(org));
    }

    @PostMapping("/{id}")
    @SaCheckPermission("org.manage")
    public ApiResponse<SystemProjectDtos.OrgResponse> update(
        @PathVariable Long id,
        @RequestBody SystemProjectDtos.UpdateOrgRequest request
    ) {
        Organization org = organizationService.update(id, request);
        return ApiResponse.ok(SystemProjectDtos.OrgResponse.from(org));
    }

    @PostMapping("/{id}/delete")
    @SaCheckPermission("org.manage")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        organizationService.delete(id);
        return ApiResponse.ok(null);
    }
}
