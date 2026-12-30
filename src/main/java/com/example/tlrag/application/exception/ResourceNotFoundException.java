package com.example.tlrag.application.exception;

import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.domain.exception.ErrorCode;

public class ResourceNotFoundException extends DomainException {

    public ResourceNotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
