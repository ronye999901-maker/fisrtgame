package com.werewolf.game.game.dto;

import com.werewolf.game.game.model.Winner;
import com.werewolf.game.game.state.GamePhase;

import java.time.LocalDateTime;
import java.util.List;

public class GameStateDTO {

    private String gameId;
    private String roomCode;
    private GamePhase currentPhase;
    private int roundNumber;
    private List<PublicPlayerDTO> players;
    private PrivatePlayerDTO myInfo; // populated personalized for current requester
    private Winner winner;
    private String nightSummary;
    private String voteSummary;
    private LocalDateTime phaseEndTime;

    public GameStateDTO() {
    }

    public GameStateDTO(
            String gameId,
            String roomCode,
            GamePhase currentPhase,
            int roundNumber,
            List<PublicPlayerDTO> players,
            PrivatePlayerDTO myInfo,
            Winner winner,
            String nightSummary,
            String voteSummary,
            LocalDateTime phaseEndTime
    ) {
        this.gameId = gameId;
        this.roomCode = roomCode;
        this.currentPhase = currentPhase;
        this.roundNumber = roundNumber;
        this.players = players;
        this.myInfo = myInfo;
        this.winner = winner;
        this.nightSummary = nightSummary;
        this.voteSummary = voteSummary;
        this.phaseEndTime = phaseEndTime;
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

    public GamePhase getCurrentPhase() {
        return currentPhase;
    }

    public void setCurrentPhase(GamePhase currentPhase) {
        this.currentPhase = currentPhase;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public void setRoundNumber(int roundNumber) {
        this.roundNumber = roundNumber;
    }

    public List<PublicPlayerDTO> getPlayers() {
        return players;
    }

    public void setPlayers(List<PublicPlayerDTO> players) {
        this.players = players;
    }

    public PrivatePlayerDTO getMyInfo() {
        return myInfo;
    }

    public void setMyInfo(PrivatePlayerDTO myInfo) {
        this.myInfo = myInfo;
    }

    public Winner getWinner() {
        return winner;
    }

    public void setWinner(Winner winner) {
        this.winner = winner;
    }

    public String getNightSummary() {
        return nightSummary;
    }

    public void setNightSummary(String nightSummary) {
        this.nightSummary = nightSummary;
    }

    public String getVoteSummary() {
        return voteSummary;
    }

    public void setVoteSummary(String voteSummary) {
        this.voteSummary = voteSummary;
    }

    public LocalDateTime getPhaseEndTime() {
        return phaseEndTime;
    }

    public void setPhaseEndTime(LocalDateTime phaseEndTime) {
        this.phaseEndTime = phaseEndTime;
    }
}
