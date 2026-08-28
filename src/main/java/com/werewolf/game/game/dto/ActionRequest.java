package com.werewolf.game.game.dto;

import com.werewolf.game.game.action.ActionType;
import jakarta.validation.constraints.NotNull;

public class ActionRequest {

    @NotNull(message = "Action type is required")
    private ActionType actionType;

    @NotNull(message = "Target user ID is required")
    private Long targetUserId;

    public ActionRequest() {
    }

    public ActionRequest(ActionType actionType, Long targetUserId) {
        this.actionType = actionType;
        this.targetUserId = targetUserId;
    }

    public ActionType getActionType() {
        return actionType;
    }

    public void setActionType(ActionType actionType) {
        this.actionType = actionType;
    }

    public Long getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId) {
        this.targetUserId = targetUserId;
    }
}
