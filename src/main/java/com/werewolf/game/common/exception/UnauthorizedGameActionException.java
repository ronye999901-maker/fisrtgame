package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedGameActionException extends WerewolfApiException {
    public UnauthorizedGameActionException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
