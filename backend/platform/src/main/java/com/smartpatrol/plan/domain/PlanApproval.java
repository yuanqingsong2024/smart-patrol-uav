package com.smartpatrol.plan.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("plan_approval")
public class PlanApproval extends BaseEntity {
    @TableField("plan_id")
    private Long planId;

    private String action;

    @TableField("from_status")
    private PlanStatus fromStatus;

    @TableField("to_status")
    private PlanStatus toStatus;

    private String reviewer;

    private String reason;

    @TableField("reviewed_at")
    private Instant reviewedAt;

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public PlanStatus getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(PlanStatus fromStatus) {
        this.fromStatus = fromStatus;
    }

    public PlanStatus getToStatus() {
        return toStatus;
    }

    public void setToStatus(PlanStatus toStatus) {
        this.toStatus = toStatus;
    }

    public String getReviewer() {
        return reviewer;
    }

    public void setReviewer(String reviewer) {
        this.reviewer = reviewer;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}
