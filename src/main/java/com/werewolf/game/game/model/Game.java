package com.werewolf.game.game.model;

import com.werewolf.game.game.action.PlayerAction;
import com.werewolf.game.game.role.Role;
import com.werewolf.game.game.state.GamePhase;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Authoritative in-memory Game state model for active matches.
 */
public class Game {

    private final String gameId;
    private final String roomCode;
    private final Long roomId;

    private GamePhase currentPhase = GamePhase.WAITING_FOR_PLAYERS;
    private int roundNumber = 1;

    private final Map<Long, GamePlayer> players = new ConcurrentHashMap<>();

    // Ephemeral phase action state
    private final Map<Long, Long> nightWerewolfVotes = new ConcurrentHashMap<>();
    private volatile Long doctorProtectedTargetId = null;
    private final Map<Long, Long> detectiveInvestigations = new ConcurrentHashMap<>();
    private final Map<Long, Long> dayVotes = new ConcurrentHashMap<>();

    private final List<PlayerAction> actionHistory = Collections.synchronizedList(new ArrayList<>());

    private Winner winner = Winner.NONE;
    private String nightSummary = "";
    private String voteSummary = "";

    private LocalDateTime phaseStartTime;
    private LocalDateTime phaseEndTime;
    private final LocalDateTime startedAt = LocalDateTime.now();
    private LocalDateTime finishedAt;

    public Game(String gameId, String roomCode, Long roomId) {
        this.gameId = gameId;
        this.roomCode = roomCode;
        this.roomId = roomId;
    }

    public void addPlayer(GamePlayer player) {
        this.players.put(player.getUserId(), player);
    }

    public GamePlayer getPlayer(Long userId) {
        return this.players.get(userId);
    }

    public List<GamePlayer> getAllPlayers() {
        return new ArrayList<>(this.players.values());
    }

    public List<GamePlayer> getAlivePlayers() {
        return this.players.values().stream()
                .filter(GamePlayer::isAlive)
                .collect(Collectors.toList());
    }

    public List<GamePlayer> getAliveWerewolves() {
        return this.players.values().stream()
                .filter(p -> p.isAlive() && p.getRole() == Role.WEREWOLF)
                .collect(Collectors.toList());
    }

    public List<GamePlayer> getAliveNonWerewolves() {
        return this.players.values().stream()
                .filter(p -> p.isAlive() && p.getRole() != Role.WEREWOLF)
                .collect(Collectors.toList());
    }

    public List<String> getWerewolfUsernames() {
        return this.players.values().stream()
                .filter(p -> p.getRole() == Role.WEREWOLF)
                .map(GamePlayer::getUsername)
                .collect(Collectors.toList());
    }

    public Winner checkWinCondition() {
        int aliveWerewolves = getAliveWerewolves().size();
        int aliveNonWerewolves = getAliveNonWerewolves().size();

        if (aliveWerewolves == 0) {
            this.winner = Winner.VILLAGERS;
            this.currentPhase = GamePhase.GAME_OVER;
            this.finishedAt = LocalDateTime.now();
            return Winner.VILLAGERS;
        }

        if (aliveWerewolves >= aliveNonWerewolves) {
            this.winner = Winner.WEREWOLVES;
            this.currentPhase = GamePhase.GAME_OVER;
            this.finishedAt = LocalDateTime.now();
            return Winner.WEREWOLVES;
        }

        return Winner.NONE;
    }

    public void clearNightActions() {
        this.nightWerewolfVotes.clear();
        this.doctorProtectedTargetId = null;
        this.detectiveInvestigations.clear();
    }

    public void clearDayVotes() {
        this.dayVotes.clear();
    }

    // Getters and Setters
    public String getGameId() {
        return gameId;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public Long getRoomId() {
        return roomId;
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

    public Map<Long, Long> getNightWerewolfVotes() {
        return nightWerewolfVotes;
    }

    public Long getDoctorProtectedTargetId() {
        return doctorProtectedTargetId;
    }

    public void setDoctorProtectedTargetId(Long doctorProtectedTargetId) {
        this.doctorProtectedTargetId = doctorProtectedTargetId;
    }

    public Map<Long, Long> getDetectiveInvestigations() {
        return detectiveInvestigations;
    }

    public Map<Long, Long> getDayVotes() {
        return dayVotes;
    }

    public List<PlayerAction> getActionHistory() {
        return actionHistory;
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

    public LocalDateTime getPhaseStartTime() {
        return phaseStartTime;
    }

    public void setPhaseStartTime(LocalDateTime phaseStartTime) {
        this.phaseStartTime = phaseStartTime;
    }

    public LocalDateTime getPhaseEndTime() {
        return phaseEndTime;
    }

    public void setPhaseEndTime(LocalDateTime phaseEndTime) {
        this.phaseEndTime = phaseEndTime;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }
}
