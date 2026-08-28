package com.werewolf.game.game.action;

import java.time.LocalDateTime;

public class PlayerAction {

    private final Long actorId;
    private final String actorUsername;
    private final ActionType actionType;
    private final Long targetId;
    private final String targetUsername;
    private final int roundNumber;
    private final LocalDateTime timestamp;

    public PlayerAction(Long actorId, String actorUsername, ActionType actionType, Long targetId, String targetUsername, int roundNumber) {
        this.actorId = actorId;
        this.actorUsername = actorUsername;
        this.actionType = actionType;
        this.targetId = targetId;
        this.targetUsername = targetUsername;
        this.roundNumber = roundNumber;
        this.timestamp = LocalDateTime.now();
    }

    public Long getActorId() {
        return actorId;
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public ActionType getActionType() {
        return actionType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public String getTargetUsername() {
        return targetUsername;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
