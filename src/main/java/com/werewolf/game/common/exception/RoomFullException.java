package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class RoomFullException extends WerewolfApiException {
    public RoomFullException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
