package com.werewolf.game.game.repository;

import com.werewolf.game.game.model.GameResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameResultRepository extends JpaRepository<GameResult, Long> {

    List<GameResult> findByRoomCodeOrderByFinishedAtDesc(String roomCode);

    List<GameResult> findTop20ByOrderByFinishedAtDesc();
}
