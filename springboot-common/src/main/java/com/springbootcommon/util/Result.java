package com.springbootcommon.util;

/**
 * 统一响应结果 - JDK21 使用 record 简化
 * record 特性：自动生成构造器、getter、equals、hashCode、toString
 */
public record Result<T>(Integer code, String message, T data) {

    public static <T> Result<T> success() {
        return new Result<>(200, "success", null);
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(200, "success", data);
    }

    public static <T> Result<T> error(String message) {
        return new Result<>(500, message, null);
    }

    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }

    public boolean isSuccess() {
        return this.code == 200;
    }
}