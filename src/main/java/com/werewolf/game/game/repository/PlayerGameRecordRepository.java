package com.werewolf.game.game.repository;

import com.werewolf.game.game.model.PlayerGameRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlayerGameRecordRepository extends JpaRepository<PlayerGameRecord, Long> {

    @Query("SELECT r.userId, COUNT(r), SUM(CASE WHEN r.won = true THEN 1 ELSE 0 END) " +
           "FROM PlayerGameRecord r GROUP BY r.userId")
    List<Object[]> aggregateStatsByUserId();

    List<PlayerGameRecord> findByUserIdOrderByFinishedAtDesc(Long userId);
}
