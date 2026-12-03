package com.example.stocknote.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ResultCode {
    SUCCESS(0, "ok", HttpStatus.OK),

    VALIDATION_ERROR(40001, "参数校验失败", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(40100, "未登录或登录已过期", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(40300, "无权限", HttpStatus.FORBIDDEN),
    NOT_FOUND(40400, "资源不存在", HttpStatus.NOT_FOUND),
    TRADE_CONFLICT(40901, "交易重放校验冲突", HttpStatus.CONFLICT),
    INVALID_BUSINESS(42201, "业务规则校验失败", HttpStatus.UNPROCESSABLE_ENTITY),
    TOO_MANY_REQUESTS(42901, "请求过于频繁", HttpStatus.TOO_MANY_REQUESTS),
    FILE_TOO_LARGE(41301, "文件超过 5MB", HttpStatus.PAYLOAD_TOO_LARGE),
    REDIS_ERROR(50301, "Redis 不可用", HttpStatus.SERVICE_UNAVAILABLE),
    INTERNAL_ERROR(50000, "系统异常", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ResultCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
