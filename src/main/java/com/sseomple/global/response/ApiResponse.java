package com.sseomple.global.response;

import com.sseomple.global.exception.ErrorCode;

/** REST 공통 응답. 성공하면 error가, 실패하면 data가 null이다. */
public record ApiResponse<T>(boolean success, T data, ErrorResponse error) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static ApiResponse<Void> error(ErrorCode errorCode) {
        return error(errorCode, errorCode.getMessage());
    }

    public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(false, null, new ErrorResponse(errorCode.name(), message));
    }

    public record ErrorResponse(String code, String message) {
    }
}
