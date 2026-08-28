package com.werewolf.game.room.repository;

import com.werewolf.game.room.model.GameRoom;
import com.werewolf.game.room.model.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GameRoomRepository extends JpaRepository<GameRoom, Long> {

    Optional<GameRoom> findByRoomCode(String roomCode);

    boolean existsByRoomCode(String roomCode);

    List<GameRoom> findByStatusOrderByCreatedAtDesc(RoomStatus status);
}
