package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class PlayerNotFoundException extends WerewolfApiException {
    public PlayerNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}
