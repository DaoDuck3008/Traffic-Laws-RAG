package com.example.tlrag.domain.exception;

public enum AuthErrorCode implements ErrorCode {

    LOGIN_FAILED(ErrorType.UNAUTHENTICATED),
    LOGIN_LOCKED(ErrorType.LIMITED),
    SESSION_EXPIRED(ErrorType.UNAUTHENTICATED),
    USER_INVALID(ErrorType.INVALID);

    private final ErrorType type;

    AuthErrorCode(ErrorType type) {
        this.type = type;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public ErrorType type() {
        return type;
    }
}
