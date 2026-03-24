package com.smartpatrol.shared.api;

import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ApiResponse<Void> handleApiException(ApiException ex) {
        return ApiResponse.error(ex.getCode(), ex.getMessage(), ex.getDetail());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
            .map(FieldError::getField)
            .collect(Collectors.joining(","));
        return ApiResponse.error(ErrorCode.INVALID_PARAM.getCode(), "Invalid parameter", detail);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ApiResponse<Void> handleConstraintViolation(ConstraintViolationException ex) {
        return ApiResponse.error(ErrorCode.INVALID_PARAM.getCode(), "Invalid parameter", ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse<Void> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        return ApiResponse.error(ErrorCode.INVALID_PARAM.getCode(), "Invalid request body", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleUnknown(Exception ex) {
        log.error("Unhandled exception", ex);
        return ApiResponse.error(ErrorCode.UNKNOWN.getCode(), ErrorCode.UNKNOWN.getDefaultMessage(), null);
    }
}
