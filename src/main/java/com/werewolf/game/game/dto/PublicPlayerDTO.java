package com.werewolf.game.game.dto;

import com.werewolf.game.game.model.GamePlayer;
import com.werewolf.game.game.role.Role;

public class PublicPlayerDTO {

    private Long userId;
    private String username;
    private boolean alive;
    private boolean connected;
    private Role revealedRole; // null while alive, revealed if dead or game over

    public PublicPlayerDTO() {
    }

    public PublicPlayerDTO(Long userId, String username, boolean alive, boolean connected, Role revealedRole) {
        this.userId = userId;
        this.username = username;
        this.alive = alive;
        this.connected = connected;
        this.revealedRole = revealedRole;
    }

    public static PublicPlayerDTO fromEntity(GamePlayer player, boolean gameOver) {
        // Only reveal role if player is dead or game is over
        Role role = (!player.isAlive() || gameOver) ? player.getRole() : null;
        return new PublicPlayerDTO(
                player.getUserId(),
                player.getUsername(),
                player.isAlive(),
                player.isConnected(),
                role
        );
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

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public Role getRevealedRole() {
        return revealedRole;
    }

    public void setRevealedRole(Role revealedRole) {
        this.revealedRole = revealedRole;
    }
}
