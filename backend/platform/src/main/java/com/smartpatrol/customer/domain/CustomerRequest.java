package com.smartpatrol.customer.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;

@TableName("customer_request")
public class CustomerRequest extends BaseEntity {
    @TableField("customer_id")
    private Long customerId;

    private CustomerRequestPriority priority = CustomerRequestPriority.MEDIUM;

    private CustomerRequestStatus status = CustomerRequestStatus.OPEN;

    private String description;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public CustomerRequestPriority getPriority() {
        return priority;
    }

    public void setPriority(CustomerRequestPriority priority) {
        this.priority = priority;
    }

    public CustomerRequestStatus getStatus() {
        return status;
    }

    public void setStatus(CustomerRequestStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
