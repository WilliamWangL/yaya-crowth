package com.yaya.growth.common;

import org.slf4j.MDC;

public record ApiResponse<T>(String code, String message, T data, String traceId) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>("0", "success", data, TraceFilter.currentTraceId());
    }

    public static ApiResponse<Void> ok() {
        return ok(null);
    }

    public static ApiResponse<Void> error(String code, String message) {
        return new ApiResponse<>(code, message, null, TraceFilter.currentTraceId());
    }

    public static ApiResponse<Void> error(ErrorCode errorCode) {
        return error(errorCode.code(), errorCode.message());
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(errorCode.code(), message, null, currentTraceId());
    }

    private static String currentTraceId() {
        String traceId = MDC.get(TraceFilter.TRACE_ID);
        return traceId == null ? "" : traceId;
    }
}
