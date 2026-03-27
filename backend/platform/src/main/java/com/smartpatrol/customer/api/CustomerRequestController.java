package com.smartpatrol.customer.api;

import com.smartpatrol.customer.application.CustomerService;
import com.smartpatrol.customer.domain.CustomerRequest;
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
@RequestMapping("/api/customer-requests")
public class CustomerRequestController {
    private final CustomerService customerService;

    public CustomerRequestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Long customerId,
        @RequestParam(required = false) String priority
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<CustomerDtos.CustomerRequestResponse> response = PageResponse.from(
                customerService.pageRequests(p, s, status, customerId, priority)
                    .convert(CustomerDtos.CustomerRequestResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<CustomerDtos.CustomerRequestResponse> requests = customerService.listRequests(status, customerId, priority)
            .stream()
            .map(CustomerDtos.CustomerRequestResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(requests);
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerDtos.CustomerRequestResponse> get(@PathVariable Long id) {
        CustomerRequest request = customerService.getRequest(id);
        return ApiResponse.ok(CustomerDtos.CustomerRequestResponse.from(request));
    }

    @PostMapping
    public ApiResponse<CustomerDtos.CustomerRequestResponse> create(
        @Valid @RequestBody CustomerDtos.CreateRequestRequest request
    ) {
        CustomerRequest entity = customerService.createRequest(request);
        return ApiResponse.ok(CustomerDtos.CustomerRequestResponse.from(entity));
    }

    @PostMapping("/{id}")
    public ApiResponse<CustomerDtos.CustomerRequestResponse> update(
        @PathVariable Long id,
        @RequestBody CustomerDtos.UpdateRequestRequest request
    ) {
        CustomerRequest entity = customerService.updateRequest(id, request);
        return ApiResponse.ok(CustomerDtos.CustomerRequestResponse.from(entity));
    }

    @GetMapping("/{id}/history")
    public ApiResponse<List<CustomerDtos.RequestHistoryResponse>> history(@PathVariable Long id) {
        return ApiResponse.ok(
            customerService.history(id).stream()
                .map(CustomerDtos.RequestHistoryResponse::from)
                .collect(Collectors.toList())
        );
    }
}
