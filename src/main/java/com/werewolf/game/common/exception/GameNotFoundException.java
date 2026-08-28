package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class GameNotFoundException extends WerewolfApiException {
    public GameNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}
