package com.vstyleshop.service;

/** Ngoại lệ khi tài khoản không có quyền thực hiện nghiệp vụ được gọi. */
public class AuthorizationException extends RuntimeException {
    public AuthorizationException(String message) {
        super(message);
    }
}
