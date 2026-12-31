package com.example.tlrag.application.exception;

import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.domain.exception.ErrorCode;

public class ServiceUnavailableException extends DomainException {

    public ServiceUnavailableException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
