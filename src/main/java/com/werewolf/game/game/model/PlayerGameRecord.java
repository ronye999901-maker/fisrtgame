package com.werewolf.game.game.model;

import com.werewolf.game.game.role.Role;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Persistent per-player record for a completed match, used for accurate leaderboard statistics.
 */
@Entity
@Table(name = "player_game_records", indexes = {
        @Index(name = "idx_player_game_records_user_id", columnList = "user_id"),
        @Index(name = "idx_player_game_records_game_id", columnList = "game_id")
})
public class PlayerGameRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false)
    private String gameId;

    @Column(name = "room_code", nullable = false)
    private String roomCode;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 50)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean won;

    @Column(nullable = false)
    private boolean survived;

    @Column(name = "finished_at", nullable = false)
    private LocalDateTime finishedAt;

    public PlayerGameRecord() {
    }

    public PlayerGameRecord(
            String gameId,
            String roomCode,
            Long userId,
            String username,
            Role role,
            boolean won,
            boolean survived,
            LocalDateTime finishedAt
    ) {
        this.gameId = gameId;
        this.roomCode = roomCode;
        this.userId = userId;
        this.username = username;
        this.role = role;
        this.won = won;
        this.survived = survived;
        this.finishedAt = finishedAt;
    }

    public Long getId() {
        return id;
    }

    public String getGameId() {
        return gameId;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public boolean isWon() {
        return won;
    }

    public boolean isSurvived() {
        return survived;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }
}
