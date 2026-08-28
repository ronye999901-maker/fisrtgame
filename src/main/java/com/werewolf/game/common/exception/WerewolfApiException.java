package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base custom runtime exception for application-specific errors.
 */
public class WerewolfApiException extends RuntimeException {

    private final HttpStatus status;

    public WerewolfApiException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
