package com.smartpatrol.shared.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record PageQuery(
    @Min(1) long page,
    @Min(1) @Max(200) long size
) {
    public static PageQuery defaultQuery() {
        return new PageQuery(1, 20);
    }
}
