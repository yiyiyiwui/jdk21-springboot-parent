package com.springbootcommon.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理 - JDK21 使用 switch pattern matching 分支处理
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        // JDK21 switch pattern matching (instanceof + cast 合一)
        String tag = switch (e) {
            case BusinessException.NotFoundEx ex  -> "[NOT_FOUND]";
            case BusinessException.ConflictEx ex  -> "[CONFLICT]";
            case BusinessException.ForbiddenEx ex -> "[FORBIDDEN]";
            default                               -> "[BUSINESS]";
        };
        log.warn("{} {}", tag, e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse("参数校验失败");
        return Result.error(400, message);
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常: ", e);
        return Result.error("系统内部错误: " + e.getMessage());
    }
}