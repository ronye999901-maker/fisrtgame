package com.werewolf.game.room.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class CreateRoomRequest {

    @Min(value = 4, message = "Minimum players cannot be less than 4")
    @Max(value = 20, message = "Minimum players cannot exceed 20")
    private int minPlayers = 5;

    @Min(value = 4, message = "Maximum players cannot be less than 4")
    @Max(value = 20, message = "Maximum players cannot exceed 20")
    private int maxPlayers = 12;

    public CreateRoomRequest() {
    }

    public CreateRoomRequest(int minPlayers, int maxPlayers) {
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public void setMinPlayers(int minPlayers) {
        this.minPlayers = minPlayers;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public void setMaxPlayers(int maxPlayers) {
        this.maxPlayers = maxPlayers;
    }
}
