package com.werewolf.game.room.model;

import com.werewolf.game.auth.model.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "game_rooms", indexes = {
        @Index(name = "idx_game_rooms_code", columnList = "room_code", unique = true)
})
public class GameRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_code", nullable = false, unique = true, length = 10)
    private String roomCode;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "host_id", nullable = false)
    private User host;

    @Column(name = "min_players", nullable = false)
    private int minPlayers = 5;

    @Column(name = "max_players", nullable = false)
    private int maxPlayers = 12;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.WAITING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<RoomPlayer> players = new ArrayList<>();

    public GameRoom() {
    }

    public GameRoom(String roomCode, User host, int minPlayers, int maxPlayers) {
        this.roomCode = roomCode;
        this.host = host;
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
        this.status = RoomStatus.WAITING;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public void addPlayer(User user, boolean isHost) {
        RoomPlayer player = new RoomPlayer(this, user, isHost);
        this.players.add(player);
    }

    public boolean removePlayer(User user) {
        return this.players.removeIf(p -> p.getUser().getId().equals(user.getId()));
    }

    public boolean hasPlayer(User user) {
        return this.players.stream().anyMatch(p -> p.getUser().getId().equals(user.getId()));
    }

    public int getPlayerCount() {
        return this.players.size();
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

    public User getHost() {
        return host;
    }

    public void setHost(User host) {
        this.host = host;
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

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<RoomPlayer> getPlayers() {
        return players;
    }

    public void setPlayers(List<RoomPlayer> players) {
        this.players = players;
    }
}
