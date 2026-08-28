package com.werewolf.game.stats.dto;

public class LeaderboardEntryDTO {

    private int rank;
    private String username;
    private int gamesPlayed;
    private int gamesWon;
    private double winRate;

    public LeaderboardEntryDTO() {
    }

    public LeaderboardEntryDTO(int rank, String username, int gamesPlayed, int gamesWon, double winRate) {
        this.rank = rank;
        this.username = username;
        this.gamesPlayed = gamesPlayed;
        this.gamesWon = gamesWon;
        this.winRate = winRate;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public void setGamesPlayed(int gamesPlayed) {
        this.gamesPlayed = gamesPlayed;
    }

    public int getGamesWon() {
        return gamesWon;
    }

    public void setGamesWon(int gamesWon) {
        this.gamesWon = gamesWon;
    }

    public double getWinRate() {
        return winRate;
    }

    public void setWinRate(double winRate) {
        this.winRate = winRate;
    }
}
