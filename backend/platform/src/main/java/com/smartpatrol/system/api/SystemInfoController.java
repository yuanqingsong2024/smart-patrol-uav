package com.smartpatrol.system.api;

import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.system.application.SystemInfoProperties;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
public class SystemInfoController {
    private final SystemInfoProperties properties;

    public SystemInfoController(SystemInfoProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/version")
    public ApiResponse<SystemDtos.VersionResponse> version() {
        return ApiResponse.ok(
            new SystemDtos.VersionResponse(
                properties.getVersion(),
                properties.getReleaseDate(),
                properties.getDescription(),
                toReleaseDtos(properties.getReleases())
            )
        );
    }

    @GetMapping("/releases")
    public ApiResponse<List<SystemDtos.ReleaseNote>> releases() {
        return ApiResponse.ok(toReleaseDtos(properties.getReleases()));
    }

    private List<SystemDtos.ReleaseNote> toReleaseDtos(List<SystemInfoProperties.ReleaseNote> releases) {
        if (releases == null) {
            return List.of();
        }
        return releases.stream()
            .map(item -> new SystemDtos.ReleaseNote(item.getVersion(), item.getDate(), item.getNotes()))
            .toList();
    }
}
