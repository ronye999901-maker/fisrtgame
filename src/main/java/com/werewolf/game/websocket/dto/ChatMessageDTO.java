package com.werewolf.game.websocket.dto;

import java.time.LocalDateTime;

public class ChatMessageDTO {

    private String sender;
    private String content;
    private boolean werewolfOnly;
    private LocalDateTime timestamp;

    public ChatMessageDTO() {
        this.timestamp = LocalDateTime.now();
    }

    public ChatMessageDTO(String sender, String content, boolean werewolfOnly) {
        this.sender = sender;
        this.content = content;
        this.werewolfOnly = werewolfOnly;
        this.timestamp = LocalDateTime.now();
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public boolean isWerewolfOnly() {
        return werewolfOnly;
    }

    public void setWerewolfOnly(boolean werewolfOnly) {
        this.werewolfOnly = werewolfOnly;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
