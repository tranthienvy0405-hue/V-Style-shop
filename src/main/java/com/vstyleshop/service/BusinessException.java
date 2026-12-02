package com.vstyleshop.service;

/** Ngoại lệ vi phạm quy tắc nghiệp vụ hoặc ràng buộc dữ liệu đầu vào. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
