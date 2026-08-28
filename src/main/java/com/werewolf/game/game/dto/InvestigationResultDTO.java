package com.werewolf.game.game.dto;

public class InvestigationResultDTO {

    private Long targetUserId;
    private String targetUsername;
    private boolean werewolf;
    private String message;

    public InvestigationResultDTO() {
    }

    public InvestigationResultDTO(Long targetUserId, String targetUsername, boolean werewolf, String message) {
        this.targetUserId = targetUserId;
        this.targetUsername = targetUsername;
        this.werewolf = werewolf;
        this.message = message;
    }

    public Long getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId) {
        this.targetUserId = targetUserId;
    }

    public String getTargetUsername() {
        return targetUsername;
    }

    public void setTargetUsername(String targetUsername) {
        this.targetUsername = targetUsername;
    }

    public boolean isWerewolf() {
        return werewolf;
    }

    public void setWerewolf(boolean werewolf) {
        this.werewolf = werewolf;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
