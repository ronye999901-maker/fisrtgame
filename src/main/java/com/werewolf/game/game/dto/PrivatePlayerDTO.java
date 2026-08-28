package com.werewolf.game.game.dto;

import com.werewolf.game.game.role.Role;

import java.util.List;

public class PrivatePlayerDTO {

    private Long userId;
    private String username;
    private Role role;
    private String roleDescription;
    private boolean alive;
    private List<String> fellowWerewolves; // only populated if role == WEREWOLF

    public PrivatePlayerDTO() {
    }

    public PrivatePlayerDTO(Long userId, String username, Role role, String roleDescription, boolean alive, List<String> fellowWerewolves) {
        this.userId = userId;
        this.username = username;
        this.role = role;
        this.roleDescription = roleDescription;
        this.alive = alive;
        this.fellowWerewolves = fellowWerewolves;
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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getRoleDescription() {
        return roleDescription;
    }

    public void setRoleDescription(String roleDescription) {
        this.roleDescription = roleDescription;
    }

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public List<String> getFellowWerewolves() {
        return fellowWerewolves;
    }

    public void setFellowWerewolves(List<String> fellowWerewolves) {
        this.fellowWerewolves = fellowWerewolves;
    }
}
