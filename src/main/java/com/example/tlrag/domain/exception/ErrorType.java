package com.example.tlrag.domain.exception;

/**
 * Loại lỗi nghiệp vụ. Adapter tự quyết định ánh xạ sang giao thức của nó (HTTP,
 * ...).
 */
public enum ErrorType {
    INVALID, NOT_FOUND, CONFLICT, FORBIDDEN, UNAVAILABLE, LIMITED, UNAUTHENTICATED
}
