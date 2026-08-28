package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends WerewolfApiException {
    public DuplicateResourceException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
