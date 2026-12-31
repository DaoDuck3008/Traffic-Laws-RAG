package com.example.tlrag.domain.exception;

public enum LawErrorCode implements ErrorCode {

    ANSWER_MODEL_NOT_CONFIGURED(ErrorType.UNAVAILABLE),
    ANSWER_MODEL_UNAVAILABLE(ErrorType.UNAVAILABLE),
    EMBEDDING_UNAVAILABLE(ErrorType.UNAVAILABLE),
    QUESTION_LIMIT_REACHED(ErrorType.LIMITED),
    ANSWER_NOT_FOUND(ErrorType.NOT_FOUND);

    private final ErrorType type;

    LawErrorCode(ErrorType type) {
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
