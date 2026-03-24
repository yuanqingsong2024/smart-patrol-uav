package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.api.IssueDtos;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.fleet.infrastructure.DeviceIssueMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class IssueService {
    private static final String DEFAULT_STATUS = "OPEN";
    private static final String DEFAULT_LEVEL = "MEDIUM";

    private final DeviceIssueMapper issueMapper;

    public IssueService(DeviceIssueMapper issueMapper) {
        this.issueMapper = issueMapper;
    }

    public List<DeviceIssue> list(String status, String level, String targetType, Long targetId) {
        LambdaQueryWrapper<DeviceIssue> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(DeviceIssue::getStatus, status.trim().toUpperCase());
        }
        if (level != null && !level.isBlank()) {
            wrapper.eq(DeviceIssue::getLevel, level.trim().toUpperCase());
        }
        if (targetType != null && !targetType.isBlank()) {
            wrapper.eq(DeviceIssue::getTargetType, targetType.trim().toUpperCase());
        }
        if (targetId != null) {
            wrapper.eq(DeviceIssue::getTargetId, targetId);
        }
        wrapper.orderByDesc(DeviceIssue::getReportedAt).orderByDesc(DeviceIssue::getCreatedAt);
        return issueMapper.selectList(wrapper);
    }

    public DeviceIssue create(IssueDtos.CreateIssueRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Issue request required", null);
        }
        DeviceIssue issue = new DeviceIssue();
        issue.setTargetType(request.targetType().trim().toUpperCase());
        issue.setTargetId(request.targetId());
        issue.setTitle(request.title());
        issue.setLevel(request.level() == null || request.level().isBlank() ? DEFAULT_LEVEL : request.level().trim().toUpperCase());
        issue.setStatus(DEFAULT_STATUS);
        issue.setDescription(request.description());
        issue.setReportedAt(Instant.now());
        issueMapper.insert(issue);
        return issue;
    }
}
