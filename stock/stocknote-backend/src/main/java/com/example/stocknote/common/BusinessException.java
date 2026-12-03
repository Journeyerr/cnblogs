package com.example.stocknote.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;
    private final HttpStatus httpStatus;
    private Integer retryAfterSeconds;

    public BusinessException(ResultCode rc) {
        this(rc, rc.getMessage());
    }

    public BusinessException(ResultCode rc, String message) {
        super(message);
        this.code = rc.getCode();
        this.httpStatus = rc.getHttpStatus();
    }

    public BusinessException(int code, HttpStatus httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public void setRetryAfterSeconds(Integer retryAfterSeconds) {
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
