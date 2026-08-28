package com.werewolf.game.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidVoteException extends WerewolfApiException {
    public InvalidVoteException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
