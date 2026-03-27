package com.smartpatrol.customer.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.customer.api.CustomerDtos;
import com.smartpatrol.customer.domain.Customer;
import com.smartpatrol.customer.domain.CustomerRequest;
import com.smartpatrol.customer.domain.CustomerRequestHistory;
import com.smartpatrol.customer.domain.CustomerRequestPriority;
import com.smartpatrol.customer.domain.CustomerRequestStatus;
import com.smartpatrol.customer.domain.CustomerStatus;
import com.smartpatrol.customer.infrastructure.CustomerMapper;
import com.smartpatrol.customer.infrastructure.CustomerRequestHistoryMapper;
import com.smartpatrol.customer.infrastructure.CustomerRequestMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final CustomerMapper customerMapper;
    private final CustomerRequestMapper requestMapper;
    private final CustomerRequestHistoryMapper historyMapper;

    public CustomerService(
        CustomerMapper customerMapper,
        CustomerRequestMapper requestMapper,
        CustomerRequestHistoryMapper historyMapper
    ) {
        this.customerMapper = customerMapper;
        this.requestMapper = requestMapper;
        this.historyMapper = historyMapper;
    }

    public Page<Customer> pageCustomers(long page, long size, String status, String keyword) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<Customer> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<Customer> wrapper = buildCustomerQuery(status, keyword);
        wrapper.orderByDesc(Customer::getCreatedAt);
        customerMapper.selectPage(result, wrapper);
        return result;
    }

    public List<Customer> listCustomers(String status, String keyword) {
        LambdaQueryWrapper<Customer> wrapper = buildCustomerQuery(status, keyword);
        wrapper.orderByDesc(Customer::getCreatedAt);
        return customerMapper.selectList(wrapper);
    }

    public Customer getCustomer(Long id) {
        Customer customer = customerMapper.selectById(id);
        if (customer == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "customer not found", id);
        }
        return customer;
    }

    @Transactional
    public Customer createCustomer(CustomerDtos.CreateCustomerRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        ensureCustomerNameAvailable(request.name(), null);
        Customer customer = new Customer();
        customer.setName(request.name());
        customer.setStatus(parseCustomerStatus(request.status()));
        customer.setContact(request.contact());
        customer.setPhone(request.phone());
        customerMapper.insert(customer);
        return customer;
    }

    @Transactional
    public Customer updateCustomer(Long id, CustomerDtos.UpdateCustomerRequest request) {
        Customer customer = getCustomer(id);
        if (request == null) {
            return customer;
        }
        if (request.name() != null && !request.name().isBlank()) {
            ensureCustomerNameAvailable(request.name(), id);
            customer.setName(request.name());
        }
        if (request.status() != null) {
            customer.setStatus(parseCustomerStatus(request.status()));
        }
        if (request.contact() != null) {
            customer.setContact(request.contact());
        }
        if (request.phone() != null) {
            customer.setPhone(request.phone());
        }
        customerMapper.updateById(customer);
        return customer;
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = getCustomer(id);
        long requests = requestMapper.selectCount(
            new LambdaQueryWrapper<CustomerRequest>().eq(CustomerRequest::getCustomerId, customer.getId())
        );
        if (requests > 0) {
            throw new ApiException(ErrorCode.CONFLICT, "customer has requests", customer.getId());
        }
        customerMapper.deleteById(customer.getId());
    }

    public Page<CustomerRequest> pageRequests(long page, long size, String status, Long customerId, String priority) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<CustomerRequest> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<CustomerRequest> wrapper = buildRequestQuery(status, customerId, priority);
        wrapper.orderByDesc(CustomerRequest::getCreatedAt);
        requestMapper.selectPage(result, wrapper);
        return result;
    }

    public List<CustomerRequest> listRequests(String status, Long customerId, String priority) {
        LambdaQueryWrapper<CustomerRequest> wrapper = buildRequestQuery(status, customerId, priority);
        wrapper.orderByDesc(CustomerRequest::getCreatedAt);
        return requestMapper.selectList(wrapper);
    }

    public CustomerRequest getRequest(Long id) {
        CustomerRequest request = requestMapper.selectById(id);
        if (request == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "request not found", id);
        }
        return request;
    }

    @Transactional
    public CustomerRequest createRequest(CustomerDtos.CreateRequestRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        if (request.customerId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "customerId required", null);
        }
        if (request.description() == null || request.description().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "description required", null);
        }
        getCustomer(request.customerId());
        CustomerRequest entity = new CustomerRequest();
        entity.setCustomerId(request.customerId());
        entity.setPriority(parsePriority(request.priority()));
        entity.setStatus(parseRequestStatus(request.status()));
        entity.setDescription(request.description());
        requestMapper.insert(entity);
        recordHistory(entity, null, entity.getStatus(), "create");
        return entity;
    }

    @Transactional
    public CustomerRequest updateRequest(Long id, CustomerDtos.UpdateRequestRequest request) {
        CustomerRequest entity = getRequest(id);
        if (request == null) {
            return entity;
        }
        if (request.customerId() != null && !request.customerId().equals(entity.getCustomerId())) {
            getCustomer(request.customerId());
            entity.setCustomerId(request.customerId());
        }
        if (request.priority() != null) {
            entity.setPriority(parsePriority(request.priority()));
        }
        if (request.description() != null) {
            entity.setDescription(request.description());
        }
        if (request.status() != null) {
            CustomerRequestStatus target = parseRequestStatus(request.status());
            validateRequestStatusTransition(entity.getStatus(), target);
            if (entity.getStatus() != target) {
                recordHistory(entity, entity.getStatus(), target, "status change");
                entity.setStatus(target);
            }
        }
        requestMapper.updateById(entity);
        return entity;
    }

    public List<CustomerRequestHistory> history(Long requestId) {
        getRequest(requestId);
        return historyMapper.selectList(
            new LambdaQueryWrapper<CustomerRequestHistory>()
                .eq(CustomerRequestHistory::getRequestId, requestId)
                .orderByDesc(CustomerRequestHistory::getChangedAt)
                .orderByDesc(CustomerRequestHistory::getCreatedAt)
        );
    }

    private LambdaQueryWrapper<Customer> buildCustomerQuery(String status, String keyword) {
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            CustomerStatus resolved = parseCustomerStatus(status);
            wrapper.eq(Customer::getStatus, resolved);
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query
                .like(Customer::getName, trimmed)
                .or()
                .like(Customer::getContact, trimmed)
                .or()
                .like(Customer::getPhone, trimmed)
            );
        }
        return wrapper;
    }

    private LambdaQueryWrapper<CustomerRequest> buildRequestQuery(String status, Long customerId, String priority) {
        LambdaQueryWrapper<CustomerRequest> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(CustomerRequest::getStatus, parseRequestStatus(status));
        }
        if (customerId != null) {
            wrapper.eq(CustomerRequest::getCustomerId, customerId);
        }
        if (priority != null && !priority.isBlank()) {
            wrapper.eq(CustomerRequest::getPriority, parsePriority(priority));
        }
        return wrapper;
    }

    private CustomerStatus parseCustomerStatus(String status) {
        if (status == null || status.isBlank()) {
            return CustomerStatus.ACTIVE;
        }
        try {
            return CustomerStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid customer status", status);
        }
    }

    private CustomerRequestStatus parseRequestStatus(String status) {
        if (status == null || status.isBlank()) {
            return CustomerRequestStatus.OPEN;
        }
        try {
            return CustomerRequestStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid request status", status);
        }
    }

    private CustomerRequestPriority parsePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return CustomerRequestPriority.MEDIUM;
        }
        try {
            return CustomerRequestPriority.valueOf(priority.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid request priority", priority);
        }
    }

    private void validateRequestStatusTransition(CustomerRequestStatus from, CustomerRequestStatus to) {
        if (from == null || to == null || from == to) {
            return;
        }
        if (from == CustomerRequestStatus.CLOSED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "request already closed", from);
        }
        if (from == CustomerRequestStatus.OPEN) {
            if (to == CustomerRequestStatus.IN_PROGRESS || to == CustomerRequestStatus.CLOSED) {
                return;
            }
        }
        if (from == CustomerRequestStatus.IN_PROGRESS && to == CustomerRequestStatus.CLOSED) {
            return;
        }
        throw new ApiException(ErrorCode.INVALID_STATE, "invalid request transition", from + " -> " + to);
    }

    private void ensureCustomerNameAvailable(String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "name required", null);
        }
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<Customer>()
            .eq(Customer::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(Customer::getId, excludeId);
        }
        Customer existing = customerMapper.selectOne(wrapper.last("limit 1"));
        if (existing != null) {
            throw new ApiException(ErrorCode.CONFLICT, "customer name already exists", name);
        }
    }

    private void recordHistory(CustomerRequest request, CustomerRequestStatus before, CustomerRequestStatus after, String note) {
        if (request == null) {
            return;
        }
        CustomerRequestHistory history = new CustomerRequestHistory();
        history.setRequestId(request.getId());
        history.setBeforeStatus(before == null ? null : before.name());
        history.setAfterStatus(after == null ? null : after.name());
        history.setNote(note);
        history.setChangedAt(Instant.now());
        historyMapper.insert(history);
    }
}
