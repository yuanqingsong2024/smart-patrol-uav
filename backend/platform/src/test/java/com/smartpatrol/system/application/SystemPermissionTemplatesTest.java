package com.smartpatrol.system.application;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SystemPermissionTemplatesTest {
    @Test
    void operatorTemplateShouldContainTaskManagePermission() {
        List<SystemPermissionTemplates.Template> templates = SystemPermissionTemplates.templates();
        SystemPermissionTemplates.Template operator = templates.stream()
            .filter(template -> "operator".equals(template.code()))
            .findFirst()
            .orElseThrow();

        assertTrue(operator.permissions().contains("task.manage"));
    }

    @Test
    void expandShouldResolveInheritedTemplates() {
        List<String> permissions = SystemPermissionTemplates.expand(List.of("template:admin"));

        assertTrue(permissions.contains("dashboard.view"));
        assertTrue(permissions.contains("task.manage"));
        assertTrue(permissions.contains("profile.password"));
    }

    @Test
    void expandShouldIgnoreBlankAndDeduplicate() {
        List<String> permissions = SystemPermissionTemplates.expand(
            List.of("", " ", "dashboard.view", "dashboard.view", "template:viewer")
        );

        assertTrue(permissions.contains("dashboard.view"));
        assertTrue(permissions.contains("plan.view"));
    }

    @Test
    void expandShouldReturnEmptyForUnknownTemplate() {
        List<String> permissions = SystemPermissionTemplates.expand(List.of("template:missing"));

        assertTrue(permissions.isEmpty());
    }

    @Test
    void expandShouldKeepExplicitPermissions() {
        List<String> permissions = SystemPermissionTemplates.expand(
            List.of("template:viewer", "custom.permission")
        );

        assertTrue(permissions.contains("dashboard.view"));
        assertTrue(permissions.contains("custom.permission"));
    }
}
