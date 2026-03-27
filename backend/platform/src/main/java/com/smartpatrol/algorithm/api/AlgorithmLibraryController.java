package com.smartpatrol.algorithm.api;

import com.smartpatrol.algorithm.application.AlgorithmService;
import com.smartpatrol.algorithm.domain.AlgorithmLibrary;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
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
@RequestMapping("/api/algorithm-libraries")
public class AlgorithmLibraryController {
    private final AlgorithmService algorithmService;

    public AlgorithmLibraryController(AlgorithmService algorithmService) {
        this.algorithmService = algorithmService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String keyword
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<AlgorithmDtos.LibraryResponse> response = PageResponse.from(
                algorithmService.pageLibraries(p, s, status, keyword).convert(AlgorithmDtos.LibraryResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<AlgorithmDtos.LibraryResponse> libraries = algorithmService.listLibraries(status, keyword).stream()
            .map(AlgorithmDtos.LibraryResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(libraries);
    }

    @GetMapping("/{id}")
    public ApiResponse<AlgorithmDtos.LibraryResponse> get(@PathVariable Long id) {
        AlgorithmLibrary library = algorithmService.getLibrary(id);
        return ApiResponse.ok(AlgorithmDtos.LibraryResponse.from(library));
    }

    @PostMapping
    public ApiResponse<AlgorithmDtos.LibraryResponse> create(
        @Valid @RequestBody AlgorithmDtos.CreateLibraryRequest request
    ) {
        AlgorithmLibrary library = algorithmService.createLibrary(request);
        return ApiResponse.ok(AlgorithmDtos.LibraryResponse.from(library));
    }

    @PostMapping("/{id}")
    public ApiResponse<AlgorithmDtos.LibraryResponse> update(
        @PathVariable Long id,
        @RequestBody AlgorithmDtos.UpdateLibraryRequest request
    ) {
        AlgorithmLibrary library = algorithmService.updateLibrary(id, request);
        return ApiResponse.ok(AlgorithmDtos.LibraryResponse.from(library));
    }

    @PostMapping("/{id}/delete")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        algorithmService.deleteLibrary(id);
        return ApiResponse.ok(null);
    }
}
