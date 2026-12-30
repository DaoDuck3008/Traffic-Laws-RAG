package com.example.tlrag.application.exception;

import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.domain.exception.ErrorCode;

public class ResourceConflictException extends DomainException {

    public ResourceConflictException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
