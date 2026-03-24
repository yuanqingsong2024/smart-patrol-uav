package com.smartpatrol.shared.error;

public class ApiException extends RuntimeException {
    private final int code;
    private final String detail;

    public ApiException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.code = errorCode.getCode();
        this.detail = null;
    }

    public ApiException(ErrorCode errorCode, String message, String detail) {
        super(message);
        this.code = errorCode.getCode();
        this.detail = detail;
    }

    public ApiException(ErrorCode errorCode, String message, Object detail) {
        super(message);
        this.code = errorCode.getCode();
        this.detail = detail == null ? null : String.valueOf(detail);
    }

    public ApiException(int code, String message, String detail) {
        super(message);
        this.code = code;
        this.detail = detail;
    }

    public int getCode() {
        return code;
    }

    public String getDetail() {
        return detail;
    }
}
