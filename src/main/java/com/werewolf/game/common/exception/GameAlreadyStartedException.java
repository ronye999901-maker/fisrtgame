package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class GameAlreadyStartedException extends WerewolfApiException {
    public GameAlreadyStartedException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
