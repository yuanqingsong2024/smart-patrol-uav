package com.smartpatrol.customer.api;

import com.smartpatrol.customer.application.CustomerService;
import com.smartpatrol.customer.domain.Customer;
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
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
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
            PageResponse<CustomerDtos.CustomerResponse> response = PageResponse.from(
                customerService.pageCustomers(p, s, status, keyword).convert(CustomerDtos.CustomerResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<CustomerDtos.CustomerResponse> customers = customerService.listCustomers(status, keyword).stream()
            .map(CustomerDtos.CustomerResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(customers);
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerDtos.CustomerResponse> get(@PathVariable Long id) {
        Customer customer = customerService.getCustomer(id);
        return ApiResponse.ok(CustomerDtos.CustomerResponse.from(customer));
    }

    @PostMapping
    public ApiResponse<CustomerDtos.CustomerResponse> create(
        @Valid @RequestBody CustomerDtos.CreateCustomerRequest request
    ) {
        Customer customer = customerService.createCustomer(request);
        return ApiResponse.ok(CustomerDtos.CustomerResponse.from(customer));
    }

    @PostMapping("/{id}")
    public ApiResponse<CustomerDtos.CustomerResponse> update(
        @PathVariable Long id,
        @RequestBody CustomerDtos.UpdateCustomerRequest request
    ) {
        Customer customer = customerService.updateCustomer(id, request);
        return ApiResponse.ok(CustomerDtos.CustomerResponse.from(customer));
    }

    @PostMapping("/{id}/delete")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        customerService.deleteCustomer(id);
        return ApiResponse.ok(null);
    }
}
