package com.werewolf.game.websocket.dto;

import java.time.LocalDateTime;

public class GameEventDTO {

    private String eventType;
    private String roomCode;
    private String message;
    private Object payload;
    private LocalDateTime timestamp;

    public GameEventDTO() {
        this.timestamp = LocalDateTime.now();
    }

    public GameEventDTO(String eventType, String roomCode, String message, Object payload) {
        this.eventType = eventType;
        this.roomCode = roomCode;
        this.message = message;
        this.payload = payload;
        this.timestamp = LocalDateTime.now();
    }

    public static GameEventDTO of(String eventType, String roomCode, String message, Object payload) {
        return new GameEventDTO(eventType, roomCode, message, payload);
    }

    public static GameEventDTO of(String eventType, String roomCode, String message) {
        return new GameEventDTO(eventType, roomCode, message, null);
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public void setRoomCode(String roomCode) {
        this.roomCode = roomCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Object getPayload() {
        return payload;
    }

    public void setPayload(Object payload) {
        this.payload = payload;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
