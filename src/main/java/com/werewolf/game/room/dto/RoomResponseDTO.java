package com.werewolf.game.room.dto;

import com.werewolf.game.room.model.GameRoom;
import com.werewolf.game.room.model.RoomStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class RoomResponseDTO {

    private Long id;
    private String roomCode;
    private Long hostId;
    private String hostUsername;
    private int minPlayers;
    private int maxPlayers;
    private int currentPlayers;
    private RoomStatus status;
    private List<RoomPlayerDTO> players;
    private LocalDateTime createdAt;

    public RoomResponseDTO() {
    }

    public RoomResponseDTO(
            Long id,
            String roomCode,
            Long hostId,
            String hostUsername,
            int minPlayers,
            int maxPlayers,
            int currentPlayers,
            RoomStatus status,
            List<RoomPlayerDTO> players,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.roomCode = roomCode;
        this.hostId = hostId;
        this.hostUsername = hostUsername;
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
        this.currentPlayers = currentPlayers;
        this.status = status;
        this.players = players;
        this.createdAt = createdAt;
    }

    public static RoomResponseDTO fromEntity(GameRoom room) {
        List<RoomPlayerDTO> playerDTOs = room.getPlayers().stream()
                .map(RoomPlayerDTO::fromEntity)
                .collect(Collectors.toList());

        return new RoomResponseDTO(
                room.getId(),
                room.getRoomCode(),
                room.getHost().getId(),
                room.getHost().getUsername(),
                room.getMinPlayers(),
                room.getMaxPlayers(),
                room.getPlayers().size(),
                room.getStatus(),
                playerDTOs,
                room.getCreatedAt()
        );
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public void setRoomCode(String roomCode) {
        this.roomCode = roomCode;
    }

    public Long getHostId() {
        return hostId;
    }

    public void setHostId(Long hostId) {
        this.hostId = hostId;
    }

    public String getHostUsername() {
        return hostUsername;
    }

    public void setHostUsername(String hostUsername) {
        this.hostUsername = hostUsername;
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

    public int getCurrentPlayers() {
        return currentPlayers;
    }

    public void setCurrentPlayers(int currentPlayers) {
        this.currentPlayers = currentPlayers;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public List<RoomPlayerDTO> getPlayers() {
        return players;
    }

    public void setPlayers(List<RoomPlayerDTO> players) {
        this.players = players;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
