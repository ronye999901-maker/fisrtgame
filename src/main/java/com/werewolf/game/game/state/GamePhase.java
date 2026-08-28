package com.werewolf.game.game.state;

public enum GamePhase {
    WAITING_FOR_PLAYERS,
    ROLE_ASSIGNMENT,
    NIGHT,
    NIGHT_RESULT,
    DAY_DISCUSSION,
    DAY_VOTING,
    VOTE_RESULT,
    CHECK_WINNER,
    GAME_OVER;

    public boolean isNight() {
        return this == NIGHT;
    }

    public boolean isVoting() {
        return this == DAY_VOTING;
    }

    public boolean isFinished() {
        return this == GAME_OVER;
    }
}
