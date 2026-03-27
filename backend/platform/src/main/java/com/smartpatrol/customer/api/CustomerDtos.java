package com.smartpatrol.customer.api;

import com.smartpatrol.customer.domain.Customer;
import com.smartpatrol.customer.domain.CustomerRequest;
import com.smartpatrol.customer.domain.CustomerRequestHistory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class CustomerDtos {
    public record CustomerResponse(
        Long id,
        Long customerId,
        String name,
        String status,
        String contact,
        String phone,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static CustomerResponse from(Customer customer) {
            if (customer == null) {
                return null;
            }
            return new CustomerResponse(
                customer.getId(),
                customer.getId(),
                customer.getName(),
                normalize(customer.getStatus() == null ? null : customer.getStatus().name()),
                customer.getContact(),
                customer.getPhone(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
            );
        }
    }

    public record CreateCustomerRequest(
        @NotBlank String name,
        String status,
        String contact,
        String phone
    ) {}

    public record UpdateCustomerRequest(
        String name,
        String status,
        String contact,
        String phone
    ) {}

    public record CustomerRequestResponse(
        Long id,
        Long requestId,
        Long customerId,
        String priority,
        String status,
        String description,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static CustomerRequestResponse from(CustomerRequest request) {
            if (request == null) {
                return null;
            }
            return new CustomerRequestResponse(
                request.getId(),
                request.getId(),
                request.getCustomerId(),
                normalize(request.getPriority() == null ? null : request.getPriority().name()),
                normalize(request.getStatus() == null ? null : request.getStatus().name()),
                request.getDescription(),
                request.getCreatedAt(),
                request.getUpdatedAt()
            );
        }
    }

    public record CreateRequestRequest(
        @NotNull Long customerId,
        String priority,
        String status,
        @NotBlank String description
    ) {}

    public record UpdateRequestRequest(
        Long customerId,
        String priority,
        String status,
        String description
    ) {}

    public record RequestHistoryResponse(
        Long id,
        Long requestId,
        String beforeStatus,
        String afterStatus,
        String note,
        Instant changedAt
    ) {
        public static RequestHistoryResponse from(CustomerRequestHistory history) {
            if (history == null) {
                return null;
            }
            return new RequestHistoryResponse(
                history.getId(),
                history.getRequestId(),
                normalize(history.getBeforeStatus()),
                normalize(history.getAfterStatus()),
                history.getNote(),
                history.getChangedAt()
            );
        }
    }

    private static String normalize(String value) {
        return value == null ? null : value.toLowerCase();
    }
}
