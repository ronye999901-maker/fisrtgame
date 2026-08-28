package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class PlayerAlreadyDeadException extends WerewolfApiException {
    public PlayerAlreadyDeadException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
