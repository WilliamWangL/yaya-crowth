package com.yaya.growth.common;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    PARAM_INVALID("40001", "参数格式错误", HttpStatus.BAD_REQUEST),
    OUT_OF_RANGE("40002", "参数超出业务范围", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED("40101", "未登录或令牌失效", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("40301", "无资源访问权限", HttpStatus.FORBIDDEN),
    NOT_FOUND("40401", "资源不存在", HttpStatus.NOT_FOUND),
    CONFLICT("40901", "幂等冲突或当前状态不允许该操作", HttpStatus.CONFLICT),
    STANDARD_NOT_APPLICABLE("42201", "当前数据不适用所选生长标准", HttpStatus.UNPROCESSABLE_ENTITY),
    RATE_LIMITED("42901", "请求频率超限", HttpStatus.TOO_MANY_REQUESTS),
    INTERNAL("50001", "系统内部错误", HttpStatus.INTERNAL_SERVER_ERROR),
    THIRD_PARTY("50201", "第三方联盟服务异常", HttpStatus.BAD_GATEWAY),
    UNAVAILABLE("50301", "服务暂不可用", HttpStatus.SERVICE_UNAVAILABLE);

    private final String code;
    private final String message;
    private final HttpStatus status;

    ErrorCode(String code, String message, HttpStatus status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }

    public HttpStatus status() {
        return status;
    }
}
