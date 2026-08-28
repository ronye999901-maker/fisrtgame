package com.werewolf.game.game.action;

public enum ActionType {
    KILL_VOTE,    // Werewolves targeting a victim at night
    PROTECT,      // Doctor choosing a target to shield
    INVESTIGATE,  // Detective probing a player
    DAY_VOTE      // Players voting to eliminate a suspect during daytime
}
