package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.IssueService;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/issues")
public class IssueController {
    private final IssueService issueService;

    public IssueController(IssueService issueService) {
        this.issueService = issueService;
    }

    @GetMapping
    public ApiResponse<List<IssueDtos.IssueResponse>> list(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "level", required = false) String level,
        @RequestParam(name = "targetType", required = false) String targetType,
        @RequestParam(name = "targetId", required = false) Long targetId
    ) {
        List<IssueDtos.IssueResponse> issues = issueService.list(status, level, targetType, targetId).stream()
            .map(IssueDtos.IssueResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(issues);
    }

    @PostMapping
    public ApiResponse<IssueDtos.IssueResponse> create(@Valid @RequestBody IssueDtos.CreateIssueRequest request) {
        DeviceIssue issue = issueService.create(request);
        return ApiResponse.ok(IssueDtos.IssueResponse.from(issue));
    }
}
