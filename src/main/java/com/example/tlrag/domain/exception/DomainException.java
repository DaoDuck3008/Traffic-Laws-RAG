package com.example.tlrag.domain.exception;

public class DomainException extends RuntimeException {

    private final transient ErrorCode errorCode;

    public DomainException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
