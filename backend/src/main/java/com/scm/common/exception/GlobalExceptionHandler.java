package com.scm.common.exception;

import com.scm.common.response.Result;
import com.scm.common.response.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理。将各类异常统一转换为 {@link Result} 结构，
 * 保证接口对外返回格式一致，并输出结构化日志便于追踪。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常 */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return Result.failure(e.getCode(), e.getMessage());
    }

    /** 参数校验异常（@Valid） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = fieldError == null ? ResultCode.PARAM_VALIDATE_FAILED.getMessage()
                : fieldError.getDefaultMessage();
        return Result.failure(ResultCode.PARAM_VALIDATE_FAILED.getCode(), message);
    }

    /** 权限不足（@PreAuthorize 鉴权拒绝），返回明确的无权限码，避免被兜底成「系统繁忙」 */
    @ExceptionHandler(AccessDeniedException.class)
    public Result<Void> handleAccessDenied(AccessDeniedException e) {
        log.warn("无访问权限: {}", e.getMessage());
        return Result.failure(ResultCode.FORBIDDEN.getCode(), "无访问权限");
    }

    /** 兜底异常 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.failure(ResultCode.SYSTEM_ERROR);
    }
}
