package com.smartpatrol.shared.api;

public class ApiResponse<T> {
    private final boolean success;
    private final T data;
    private final Integer code;
    private final String message;
    private final String detail;

    private ApiResponse(boolean success, T data, Integer code, String message, String detail) {
        this.success = success;
        this.data = data;
        this.code = code;
        this.message = message;
        this.detail = detail;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, null, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, null, message, null);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, null, 1000, message, null);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(false, null, code, message, null);
    }

    public static <T> ApiResponse<T> error(int code, String message, String detail) {
        return new ApiResponse<>(false, null, code, message, detail);
    }

    public boolean isSuccess() {
        return success;
    }

    public T getData() {
        return data;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public String getDetail() {
        return detail;
    }
}
