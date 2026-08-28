package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends WerewolfApiException {
    public InvalidCredentialsException(String message) {
        super(message, HttpStatus.UNAUTHORIZED);
    }
}
