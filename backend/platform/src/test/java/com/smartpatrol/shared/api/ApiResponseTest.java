package com.smartpatrol.shared.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ApiResponseTest {
    @Test
    void okResponseShouldWrapData() {
        ApiResponse<String> response = ApiResponse.ok("demo");

        assertTrue(response.isSuccess());
        assertEquals("demo", response.getData());
        assertNull(response.getCode());
    }

    @Test
    void errorResponseShouldSetCodeAndMessage() {
        ApiResponse<Void> response = ApiResponse.error(4001, "invalid");

        assertFalse(response.isSuccess());
        assertEquals(4001, response.getCode());
        assertEquals("invalid", response.getMessage());
    }
}
