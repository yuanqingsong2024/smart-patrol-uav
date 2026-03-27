package com.smartpatrol.algorithm.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.algorithm.api.AlgorithmDtos;
import com.smartpatrol.algorithm.domain.AlgorithmAlertTemplate;
import com.smartpatrol.algorithm.infrastructure.AlgorithmAlertTemplateMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlgorithmAlertTemplateService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final AlgorithmAlertTemplateMapper templateMapper;

    public AlgorithmAlertTemplateService(AlgorithmAlertTemplateMapper templateMapper) {
        this.templateMapper = templateMapper;
    }

    public Page<AlgorithmAlertTemplate> page(long page, long size, String status, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<AlgorithmAlertTemplate> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<AlgorithmAlertTemplate> wrapper = buildQuery(status, keyword);
        wrapper.orderByDesc(AlgorithmAlertTemplate::getCreatedAt);
        templateMapper.selectPage(result, wrapper);
        return result;
    }

    public List<AlgorithmAlertTemplate> list(String status, String keyword) {
        LambdaQueryWrapper<AlgorithmAlertTemplate> wrapper = buildQuery(status, keyword);
        wrapper.orderByDesc(AlgorithmAlertTemplate::getCreatedAt);
        return templateMapper.selectList(wrapper);
    }

    public List<AlgorithmAlertTemplate> listActive() {
        return templateMapper.selectList(
            new LambdaQueryWrapper<AlgorithmAlertTemplate>()
                .eq(AlgorithmAlertTemplate::getStatus, "ACTIVE")
                .orderByDesc(AlgorithmAlertTemplate::getCreatedAt)
        );
    }

    public AlgorithmAlertTemplate get(Long id) {
        AlgorithmAlertTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "alert template not found", id);
        }
        return template;
    }

    @Transactional
    public AlgorithmAlertTemplate create(AlgorithmDtos.AlertTemplateRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        String code = normalize(request.code());
        if (code == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "code required", null);
        }
        ensureCodeAvailable(code, null);
        AlgorithmAlertTemplate template = new AlgorithmAlertTemplate();
        template.setCode(code);
        template.setName(normalize(request.name()));
        template.setLevel(normalize(request.level()));
        template.setReason(normalize(request.reason()));
        template.setStatus(normalizeStatus(request.status()));
        templateMapper.insert(template);
        return template;
    }

    @Transactional
    public AlgorithmAlertTemplate update(Long id, AlgorithmDtos.AlertTemplateRequest request) {
        AlgorithmAlertTemplate template = get(id);
        if (request == null) {
            return template;
        }
        if (request.code() != null && !request.code().isBlank()) {
            String code = normalize(request.code());
            ensureCodeAvailable(code, id);
            template.setCode(code);
        }
        if (request.name() != null) {
            template.setName(normalize(request.name()));
        }
        if (request.level() != null) {
            template.setLevel(normalize(request.level()));
        }
        if (request.reason() != null) {
            template.setReason(normalize(request.reason()));
        }
        if (request.status() != null) {
            template.setStatus(normalizeStatus(request.status()));
        }
        templateMapper.updateById(template);
        return template;
    }

    @Transactional
    public void delete(Long id) {
        AlgorithmAlertTemplate template = get(id);
        templateMapper.deleteById(template.getId());
    }

    private LambdaQueryWrapper<AlgorithmAlertTemplate> buildQuery(String status, String keyword) {
        LambdaQueryWrapper<AlgorithmAlertTemplate> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(AlgorithmAlertTemplate::getStatus, status.trim().toUpperCase());
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query
                .like(AlgorithmAlertTemplate::getCode, trimmed)
                .or()
                .like(AlgorithmAlertTemplate::getName, trimmed)
                .or()
                .like(AlgorithmAlertTemplate::getReason, trimmed)
            );
        }
        return wrapper;
    }

    private void ensureCodeAvailable(String code, Long excludeId) {
        LambdaQueryWrapper<AlgorithmAlertTemplate> wrapper = new LambdaQueryWrapper<AlgorithmAlertTemplate>()
            .eq(AlgorithmAlertTemplate::getCode, code);
        if (excludeId != null) {
            wrapper.ne(AlgorithmAlertTemplate::getId, excludeId);
        }
        AlgorithmAlertTemplate existing = templateMapper.selectOne(wrapper.last("limit 1"));
        if (existing != null) {
            throw new ApiException(ErrorCode.CONFLICT, "template code exists", code);
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "ACTIVE";
        }
        return status.trim().toUpperCase();
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
