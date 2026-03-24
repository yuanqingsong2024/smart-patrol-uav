package com.smartpatrol.shared.error;

public enum ErrorCode {
    UNKNOWN(1000, "Unknown error"),
    INVALID_PARAM(1001, "Invalid parameter"),
    FORBIDDEN(1002, "Permission denied"),
    NOT_FOUND(1003, "Resource not found"),
    CONFLICT(1004, "Conflict"),
    INVALID_STATE(1005, "Invalid state"),
    RATE_LIMITED(1006, "Rate limited");

    private final int code;
    private final String defaultMessage;

    ErrorCode(int code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
