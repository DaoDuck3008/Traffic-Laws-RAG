package com.example.app.application.exception;

import com.example.app.domain.exception.DomainException;
import com.example.app.domain.exception.ErrorCode;

public class ResourceNotFoundException extends DomainException {

    public ResourceNotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
