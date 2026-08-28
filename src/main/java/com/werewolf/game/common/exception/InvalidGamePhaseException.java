package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidGamePhaseException extends WerewolfApiException {
    public InvalidGamePhaseException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
