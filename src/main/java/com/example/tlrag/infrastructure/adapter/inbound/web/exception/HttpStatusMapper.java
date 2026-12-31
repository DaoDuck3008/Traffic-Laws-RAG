package com.example.tlrag.infrastructure.adapter.inbound.web.exception;

import com.example.tlrag.domain.exception.ErrorType;
import org.springframework.http.HttpStatus;

final class HttpStatusMapper {

    private HttpStatusMapper() {
    }

    static HttpStatus toStatus(ErrorType type) {
        return switch (type) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
        };
    }
}
