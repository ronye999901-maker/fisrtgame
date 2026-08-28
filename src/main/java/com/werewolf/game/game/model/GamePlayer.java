package com.werewolf.game.game.model;

import com.werewolf.game.game.role.Role;

public class GamePlayer {

    private final Long userId;
    private final String username;
    private Role role;
    private boolean alive = true;
    private boolean connected = true;
    private String causeOfDeath;

    public GamePlayer(Long userId, String username) {
        this.userId = userId;
        this.username = username;
    }

    public GamePlayer(Long userId, String username, Role role) {
        this.userId = userId;
        this.username = username;
        this.role = role;
    }

    public void eliminate(String cause) {
        this.alive = false;
        this.causeOfDeath = cause;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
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

    public String getCauseOfDeath() {
        return causeOfDeath;
    }

    public void setCauseOfDeath(String causeOfDeath) {
        this.causeOfDeath = causeOfDeath;
    }
}
