package com.springbootcommon.util;

import lombok.Getter;

/**
 * 业务异常 - JDK21 使用 sealed class 约束子类
 */
@Getter
public sealed class BusinessException extends RuntimeException
        permits BusinessException.NotFoundEx, BusinessException.ConflictEx, BusinessException.ForbiddenEx {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    /** 404 - 资源不存在 */
    public static final class NotFoundEx extends BusinessException {
        public NotFoundEx(String message) { super(404, message); }
    }

    /** 409 - 资源冲突（如用户名重复） */
    public static final class ConflictEx extends BusinessException {
        public ConflictEx(String message) { super(409, message); }
    }

    /** 403 - 无权限 */
    public static final class ForbiddenEx extends BusinessException {
        public ForbiddenEx(String message) { super(403, message); }
    }

    // 工厂方法
    public static BusinessException notFound(String msg)  { return new NotFoundEx(msg); }
    public static BusinessException conflict(String msg)  { return new ConflictEx(msg); }
    public static BusinessException forbidden(String msg) { return new ForbiddenEx(msg); }
    public static BusinessException of(int code, String msg) {return new BusinessException(code, msg);}

}