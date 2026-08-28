package com.werewolf.game.stats.dto;

import com.werewolf.game.game.model.GameResult;
import com.werewolf.game.game.model.Winner;

import java.time.Duration;
import java.time.LocalDateTime;

public class RecentMatchDTO {

    private String gameId;
    private String roomCode;
    private Winner winner;
    private int roundsPlayed;
    private int totalPlayers;
    private long durationSeconds;
    private LocalDateTime finishedAt;

    public RecentMatchDTO() {
    }

    public RecentMatchDTO(String gameId, String roomCode, Winner winner, int roundsPlayed, int totalPlayers, long durationSeconds, LocalDateTime finishedAt) {
        this.gameId = gameId;
        this.roomCode = roomCode;
        this.winner = winner;
        this.roundsPlayed = roundsPlayed;
        this.totalPlayers = totalPlayers;
        this.durationSeconds = durationSeconds;
        this.finishedAt = finishedAt;
    }

    public static RecentMatchDTO fromEntity(GameResult result) {
        long duration = 0;
        if (result.getStartedAt() != null && result.getFinishedAt() != null) {
            duration = Duration.between(result.getStartedAt(), result.getFinishedAt()).getSeconds();
        }

        return new RecentMatchDTO(
                result.getGameId(),
                result.getRoomCode(),
                result.getWinner(),
                result.getRoundsPlayed(),
                result.getTotalPlayers(),
                duration,
                result.getFinishedAt()
        );
    }

    public String getGameId() {
        return gameId;
    }

    public void setGameId(String gameId) {
        this.gameId = gameId;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public void setRoomCode(String roomCode) {
        this.roomCode = roomCode;
    }

    public Winner getWinner() {
        return winner;
    }

    public void setWinner(Winner winner) {
        this.winner = winner;
    }

    public int getRoundsPlayed() {
        return roundsPlayed;
    }

    public void setRoundsPlayed(int roundsPlayed) {
        this.roundsPlayed = roundsPlayed;
    }

    public int getTotalPlayers() {
        return totalPlayers;
    }

    public void setTotalPlayers(int totalPlayers) {
        this.totalPlayers = totalPlayers;
    }

    public long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }
}
