package com.smartpatrol.system.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class SystemPermissionTemplates {
    public record Template(String code, String name, List<String> permissions, List<String> inherits) {}

    private static final List<Template> TEMPLATES = List.of(
        new Template(
            "viewer",
            "只读",
            List.of(
                "dashboard.view",
                "plan.view",
                "task.view",
                "device.view",
                "pilot.view",
                "media.view",
                "customer.view",
                "log.view",
                "profile.view",
                "algo.view",
                "report.view"
            ),
            List.of()
        ),
        new Template(
            "operator",
            "运维",
            List.of(
                "plan.create",
                "plan.update",
                "plan.approve",
                "task.manage",
                "task.cancel",
                "task.retry",
                "task.pause",
                "task.resume",
                "device.create",
                "device.update",
                "device.delete",
                "device.bind",
                "pilot.create",
                "pilot.update",
                "pilot.delete",
                "pilot.assign",
                "media.upload",
                "media.delete",
                "customer.create",
                "customer.update",
                "customer.delete"
            ),
            List.of("viewer")
        ),
        new Template(
            "admin",
            "管理员",
            List.of(
                "org.manage",
                "project.manage",
                "user.manage",
                "role.manage",
                "log.download",
                "profile.update",
                "profile.password",
                "algo.update",
                "algo.enable",
                "algo.disable"
            ),
            List.of("operator")
        )
    );

    private SystemPermissionTemplates() {
    }

    public static List<Template> templates() {
        return TEMPLATES;
    }

    public static List<String> expand(List<String> rawPermissions) {
        if (rawPermissions == null || rawPermissions.isEmpty()) {
            return List.of();
        }
        Set<String> resolved = new LinkedHashSet<>();
        for (String permission : rawPermissions) {
            if (permission == null || permission.isBlank()) {
                continue;
            }
            String trimmed = permission.trim();
            if (trimmed.toLowerCase(Locale.ROOT).startsWith("template:")) {
                String code = trimmed.substring("template:".length()).trim();
                resolved.addAll(resolveTemplatePermissions(code));
                continue;
            }
            resolved.add(trimmed);
        }
        return new ArrayList<>(resolved);
    }

    private static List<String> resolveTemplatePermissions(String code) {
        if (code == null || code.isBlank()) {
            return List.of();
        }
        Template template = TEMPLATES.stream()
            .filter(item -> item.code().equalsIgnoreCase(code.trim()))
            .findFirst()
            .orElse(null);
        if (template == null) {
            return List.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String inherit : template.inherits()) {
            result.addAll(resolveTemplatePermissions(inherit));
        }
        result.addAll(template.permissions());
        return new ArrayList<>(result);
    }
}
