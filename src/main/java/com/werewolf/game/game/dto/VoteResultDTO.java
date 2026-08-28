package com.werewolf.game.game.dto;

import com.werewolf.game.game.role.Role;

import java.util.Map;

public class VoteResultDTO {

    private Long eliminatedUserId;
    private String eliminatedUsername;
    private Role revealedRole;
    private boolean tie;
    private Map<String, Integer> voteTally;
    private String announcement;

    public VoteResultDTO() {
    }

    public VoteResultDTO(Long eliminatedUserId, String eliminatedUsername, Role revealedRole, boolean tie, Map<String, Integer> voteTally, String announcement) {
        this.eliminatedUserId = eliminatedUserId;
        this.eliminatedUsername = eliminatedUsername;
        this.revealedRole = revealedRole;
        this.tie = tie;
        this.voteTally = voteTally;
        this.announcement = announcement;
    }

    public Long getEliminatedUserId() {
        return eliminatedUserId;
    }

    public void setEliminatedUserId(Long eliminatedUserId) {
        this.eliminatedUserId = eliminatedUserId;
    }

    public String getEliminatedUsername() {
        return eliminatedUsername;
    }

    public void setEliminatedUsername(String eliminatedUsername) {
        this.eliminatedUsername = eliminatedUsername;
    }

    public Role getRevealedRole() {
        return revealedRole;
    }

    public void setRevealedRole(Role revealedRole) {
        this.revealedRole = revealedRole;
    }

    public boolean isTie() {
        return tie;
    }

    public void setTie(boolean tie) {
        this.tie = tie;
    }

    public Map<String, Integer> getVoteTally() {
        return voteTally;
    }

    public void setVoteTally(Map<String, Integer> voteTally) {
        this.voteTally = voteTally;
    }

    public String getAnnouncement() {
        return announcement;
    }

    public void setAnnouncement(String announcement) {
        this.announcement = announcement;
    }
}
