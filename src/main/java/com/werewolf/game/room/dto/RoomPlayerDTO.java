package com.werewolf.game.room.dto;

import com.werewolf.game.room.model.RoomPlayer;

import java.time.LocalDateTime;

public class RoomPlayerDTO {

    private Long id;
    private Long userId;
    private String username;
    private boolean isHost;
    private LocalDateTime joinedAt;

    public RoomPlayerDTO() {
    }

    public RoomPlayerDTO(Long id, Long userId, String username, boolean isHost, LocalDateTime joinedAt) {
        this.id = id;
        this.userId = userId;
        this.username = username;
        this.isHost = isHost;
        this.joinedAt = joinedAt;
    }

    public static RoomPlayerDTO fromEntity(RoomPlayer player) {
        return new RoomPlayerDTO(
                player.getId(),
                player.getUser().getId(),
                player.getUser().getUsername(),
                player.isHost(),
                player.getJoinedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public boolean isHost() {
        return isHost;
    }

    public void setHost(boolean host) {
        isHost = host;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
