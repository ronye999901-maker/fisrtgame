package com.werewolf.game.game.role;

public enum Role {
    WEREWOLF(Team.WEREWOLF, "Eliminate all villagers at night and maintain majority"),
    VILLAGER(Team.VILLAGER, "Discuss and vote during the day to eliminate all werewolves"),
    DOCTOR(Team.VILLAGER, "Choose one player each night to protect from werewolf attacks"),
    DETECTIVE(Team.VILLAGER, "Investigate one player each night to discover if they are a werewolf");

    private final Team team;
    private final String description;

    Role(Team team, String description) {
        this.team = team;
        this.description = description;
    }

    public Team getTeam() {
        return team;
    }

    public String getDescription() {
        return description;
    }

    public boolean isWerewolf() {
        return this == WEREWOLF;
    }
}
