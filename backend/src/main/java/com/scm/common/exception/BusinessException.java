package com.scm.common.exception;

import com.scm.common.response.ResultCode;
import lombok.Getter;

/**
 * 业务异常。由业务代码主动抛出，统一由 {@link GlobalExceptionHandler} 捕获并转换为标准响应。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
