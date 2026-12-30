package com.example.tlrag.domain.exception;

public enum ProductErrorCode implements ErrorCode {

    PRODUCT_INVALID(ErrorType.INVALID),
    PRODUCT_NOT_FOUND(ErrorType.NOT_FOUND),
    PRODUCT_SKU_EXISTS(ErrorType.CONFLICT),
    PRODUCT_VERSION_CONFLICT(ErrorType.CONFLICT);

    private final ErrorType type;

    ProductErrorCode(ErrorType type) {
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
