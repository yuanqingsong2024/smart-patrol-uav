package com.smartpatrol.algorithm.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.algorithm.api.AlgorithmDtos;
import com.smartpatrol.algorithm.domain.AlgorithmInstance;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceStatus;
import com.smartpatrol.algorithm.domain.AlgorithmLibrary;
import com.smartpatrol.algorithm.domain.AlgorithmLibraryStatus;
import com.smartpatrol.algorithm.infrastructure.AlgorithmInstanceMapper;
import com.smartpatrol.algorithm.infrastructure.AlgorithmLibraryMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlgorithmService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final AlgorithmLibraryMapper libraryMapper;
    private final AlgorithmInstanceMapper instanceMapper;
    private final ObjectMapper objectMapper;

    public AlgorithmService(
        AlgorithmLibraryMapper libraryMapper,
        AlgorithmInstanceMapper instanceMapper,
        ObjectMapper objectMapper
    ) {
        this.libraryMapper = libraryMapper;
        this.instanceMapper = instanceMapper;
        this.objectMapper = objectMapper;
    }

    public Page<AlgorithmLibrary> pageLibraries(long page, long size, String status, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<AlgorithmLibrary> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<AlgorithmLibrary> wrapper = buildLibraryQuery(status, keyword);
        wrapper.orderByDesc(AlgorithmLibrary::getCreatedAt);
        libraryMapper.selectPage(result, wrapper);
        return result;
    }

    public List<AlgorithmLibrary> listLibraries(String status, String keyword) {
        LambdaQueryWrapper<AlgorithmLibrary> wrapper = buildLibraryQuery(status, keyword);
        wrapper.orderByDesc(AlgorithmLibrary::getCreatedAt);
        return libraryMapper.selectList(wrapper);
    }

    public AlgorithmLibrary getLibrary(Long id) {
        AlgorithmLibrary library = libraryMapper.selectById(id);
        if (library == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "algorithm library not found", id);
        }
        return library;
    }

    @Transactional
    public AlgorithmLibrary createLibrary(AlgorithmDtos.CreateLibraryRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        ensureLibraryNameAvailable(request.name(), null);
        AlgorithmLibrary library = new AlgorithmLibrary();
        library.setName(request.name());
        library.setVendor(normalize(request.vendor()));
        library.setVersion(normalize(request.version()));
        library.setStatus(parseLibraryStatus(request.status(), AlgorithmLibraryStatus.ACTIVE));
        library.setDependencies(joinList(request.dependencies()));
        libraryMapper.insert(library);
        return library;
    }

    @Transactional
    public AlgorithmLibrary updateLibrary(Long id, AlgorithmDtos.UpdateLibraryRequest request) {
        AlgorithmLibrary library = getLibrary(id);
        if (request == null) {
            return library;
        }
        if (request.name() != null && !request.name().isBlank()) {
            ensureLibraryNameAvailable(request.name(), id);
            library.setName(request.name());
        }
        if (request.vendor() != null) {
            library.setVendor(normalize(request.vendor()));
        }
        if (request.version() != null) {
            library.setVersion(normalize(request.version()));
        }
        if (request.status() != null) {
            library.setStatus(parseLibraryStatus(request.status(), library.getStatus()));
        }
        if (request.dependencies() != null) {
            library.setDependencies(joinList(request.dependencies()));
        }
        libraryMapper.updateById(library);
        return library;
    }

    @Transactional
    public void deleteLibrary(Long id) {
        AlgorithmLibrary library = getLibrary(id);
        long count = instanceMapper.selectCount(
            new LambdaQueryWrapper<AlgorithmInstance>().eq(AlgorithmInstance::getLibraryId, library.getId())
        );
        if (count > 0) {
            throw new ApiException(ErrorCode.CONFLICT, "library has instances", library.getId());
        }
        libraryMapper.deleteById(library.getId());
    }

    public Page<AlgorithmInstance> pageInstances(
        long page,
        long size,
        String status,
        Long libraryId,
        String projectId,
        String keyword
    ) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<AlgorithmInstance> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<AlgorithmInstance> wrapper = buildInstanceQuery(status, libraryId, projectId, keyword);
        wrapper.orderByDesc(AlgorithmInstance::getCreatedAt);
        instanceMapper.selectPage(result, wrapper);
        return result;
    }

    public List<AlgorithmInstance> listInstances(String status, Long libraryId, String projectId, String keyword) {
        LambdaQueryWrapper<AlgorithmInstance> wrapper = buildInstanceQuery(status, libraryId, projectId, keyword);
        wrapper.orderByDesc(AlgorithmInstance::getCreatedAt);
        return instanceMapper.selectList(wrapper);
    }

    public AlgorithmInstance getInstance(Long id) {
        AlgorithmInstance instance = instanceMapper.selectById(id);
        if (instance == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "algorithm instance not found", id);
        }
        return instance;
    }

    @Transactional
    public AlgorithmInstance createInstance(AlgorithmDtos.CreateInstanceRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        AlgorithmLibrary library = getLibrary(request.libraryId());
        AlgorithmInstance instance = new AlgorithmInstance();
        instance.setLibraryId(library.getId());
        instance.setName(request.name());
        instance.setStatus(parseInstanceStatus(request.status(), AlgorithmInstanceStatus.STOPPED));
        instance.setProjectId(normalize(request.projectId()));
        instance.setRegionId(normalize(request.regionId()));
        instance.setConfigParams(normalizeParams(request.params()));
        instance.setTrafficPercent(normalizeTrafficPercent(request.trafficPercent(), 100));
        instance.setVersion(library.getVersion());
        instanceMapper.insert(instance);
        return instance;
    }

    @Transactional
    public AlgorithmInstance updateInstance(Long id, AlgorithmDtos.UpdateInstanceRequest request) {
        AlgorithmInstance instance = getInstance(id);
        if (request == null) {
            return instance;
        }
        if (request.name() != null && !request.name().isBlank()) {
            instance.setName(request.name());
        }
        if (request.status() != null) {
            instance.setStatus(parseInstanceStatus(request.status(), instance.getStatus()));
        }
        if (request.projectId() != null) {
            instance.setProjectId(normalize(request.projectId()));
        }
        if (request.regionId() != null) {
            instance.setRegionId(normalize(request.regionId()));
        }
        if (request.libraryId() != null && !request.libraryId().equals(instance.getLibraryId())) {
            AlgorithmLibrary library = getLibrary(request.libraryId());
            instance.setLibraryId(library.getId());
            updateInstanceVersion(instance, library.getVersion());
        }
        instanceMapper.updateById(instance);
        return instance;
    }

    @Transactional
    public AlgorithmInstance updateConfig(Long id, AlgorithmDtos.UpdateConfigRequest request) {
        AlgorithmInstance instance = getInstance(id);
        if (request == null) {
            return instance;
        }
        if (request.params() != null) {
            instance.setConfigParams(normalizeParams(request.params()));
        }
        if (request.trafficPercent() != null) {
            instance.setTrafficPercent(normalizeTrafficPercent(request.trafficPercent(), instance.getTrafficPercent()));
        }
        if (request.version() != null && !request.version().isBlank()) {
            updateInstanceVersion(instance, normalize(request.version()));
        }
        instanceMapper.updateById(instance);
        return instance;
    }

    @Transactional
    public AlgorithmInstance start(Long id) {
        AlgorithmInstance instance = getInstance(id);
        instance.setStatus(AlgorithmInstanceStatus.RUNNING);
        instanceMapper.updateById(instance);
        return instance;
    }

    @Transactional
    public AlgorithmInstance stop(Long id) {
        AlgorithmInstance instance = getInstance(id);
        instance.setStatus(AlgorithmInstanceStatus.STOPPED);
        instanceMapper.updateById(instance);
        return instance;
    }

    @Transactional
    public AlgorithmInstance rollback(Long id) {
        AlgorithmInstance instance = getInstance(id);
        if (instance.getLastVersion() == null || instance.getLastVersion().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "no previous version", null);
        }
        String current = instance.getVersion();
        instance.setVersion(instance.getLastVersion());
        instance.setLastVersion(current);
        instanceMapper.updateById(instance);
        return instance;
    }

    public Map<String, Object> parseParams(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid params json", ex.getMessage());
        }
    }

    private LambdaQueryWrapper<AlgorithmLibrary> buildLibraryQuery(String status, String keyword) {
        LambdaQueryWrapper<AlgorithmLibrary> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(AlgorithmLibrary::getStatus, parseLibraryStatus(status, null));
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query
                .like(AlgorithmLibrary::getName, trimmed)
                .or()
                .like(AlgorithmLibrary::getVendor, trimmed)
                .or()
                .like(AlgorithmLibrary::getVersion, trimmed)
            );
        }
        return wrapper;
    }

    private LambdaQueryWrapper<AlgorithmInstance> buildInstanceQuery(
        String status,
        Long libraryId,
        String projectId,
        String keyword
    ) {
        LambdaQueryWrapper<AlgorithmInstance> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(AlgorithmInstance::getStatus, parseInstanceStatus(status, null));
        }
        if (libraryId != null) {
            wrapper.eq(AlgorithmInstance::getLibraryId, libraryId);
        }
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq(AlgorithmInstance::getProjectId, projectId.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query
                .like(AlgorithmInstance::getName, trimmed)
                .or()
                .like(AlgorithmInstance::getRegionId, trimmed)
            );
        }
        return wrapper;
    }

    private void updateInstanceVersion(AlgorithmInstance instance, String version) {
        if (version == null || version.isBlank()) {
            return;
        }
        String current = instance.getVersion();
        if (current != null && current.equals(version)) {
            return;
        }
        instance.setLastVersion(current);
        instance.setVersion(version);
    }

    private void ensureLibraryNameAvailable(String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "name required", null);
        }
        LambdaQueryWrapper<AlgorithmLibrary> wrapper = new LambdaQueryWrapper<AlgorithmLibrary>()
            .eq(AlgorithmLibrary::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(AlgorithmLibrary::getId, excludeId);
        }
        AlgorithmLibrary existing = libraryMapper.selectOne(wrapper.last("limit 1"));
        if (existing != null) {
            throw new ApiException(ErrorCode.CONFLICT, "library name exists", name);
        }
    }

    private AlgorithmLibraryStatus parseLibraryStatus(String status, AlgorithmLibraryStatus fallback) {
        if (status == null || status.isBlank()) {
            return fallback;
        }
        try {
            return AlgorithmLibraryStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid library status", status);
        }
    }

    private AlgorithmInstanceStatus parseInstanceStatus(String status, AlgorithmInstanceStatus fallback) {
        if (status == null || status.isBlank()) {
            return fallback;
        }
        try {
            return AlgorithmInstanceStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid instance status", status);
        }
    }

    private String normalizeParams(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(params);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid params", ex.getMessage());
        }
    }

    private Integer normalizeTrafficPercent(Integer percent, Integer fallback) {
        if (percent == null) {
            return fallback;
        }
        if (percent < 0 || percent > 100) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "traffic percent out of range", percent);
        }
        return percent;
    }

    private String joinList(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        Set<String> normalized = values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .collect(Collectors.toSet());
        if (normalized.isEmpty()) {
            return null;
        }
        return String.join(",", normalized);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
