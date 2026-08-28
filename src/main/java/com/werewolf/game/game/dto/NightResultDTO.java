package com.werewolf.game.game.dto;

public class NightResultDTO {

    private Long victimId;
    private String victimUsername;
    private boolean protectedByDoctor;
    private boolean someoneDied;
    private String announcement;

    public NightResultDTO() {
    }

    public NightResultDTO(Long victimId, String victimUsername, boolean protectedByDoctor, boolean someoneDied, String announcement) {
        this.victimId = victimId;
        this.victimUsername = victimUsername;
        this.protectedByDoctor = protectedByDoctor;
        this.someoneDied = someoneDied;
        this.announcement = announcement;
    }

    public Long getVictimId() {
        return victimId;
    }

    public void setVictimId(Long victimId) {
        this.victimId = victimId;
    }

    public String getVictimUsername() {
        return victimUsername;
    }

    public void setVictimUsername(String victimUsername) {
        this.victimUsername = victimUsername;
    }

    public boolean isProtectedByDoctor() {
        return protectedByDoctor;
    }

    public void setProtectedByDoctor(boolean protectedByDoctor) {
        this.protectedByDoctor = protectedByDoctor;
    }

    public boolean isSomeoneDied() {
        return someoneDied;
    }

    public void setSomeoneDied(boolean someoneDied) {
        this.someoneDied = someoneDied;
    }

    public String getAnnouncement() {
        return announcement;
    }

    public void setAnnouncement(String announcement) {
        this.announcement = announcement;
    }
}
