package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class RoomNotFoundException extends WerewolfApiException {
    public RoomNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}
