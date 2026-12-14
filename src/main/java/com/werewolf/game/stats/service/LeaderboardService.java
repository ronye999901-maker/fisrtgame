package com.werewolf.game.stats.service;

import com.werewolf.game.auth.model.User;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.game.repository.PlayerGameRecordRepository;
import com.werewolf.game.stats.dto.LeaderboardEntryDTO;
import com.werewolf.game.stats.dto.RecentMatchDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class LeaderboardService {

    private final UserRepository userRepository;
    private final GameResultRepository gameResultRepository;
    private final PlayerGameRecordRepository playerGameRecordRepository;

    public LeaderboardService(
            UserRepository userRepository,
            GameResultRepository gameResultRepository,
            PlayerGameRecordRepository playerGameRecordRepository
    ) {
        this.userRepository = userRepository;
        this.gameResultRepository = gameResultRepository;
        this.playerGameRecordRepository = playerGameRecordRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDTO> getLeaderboard() {
        List<User> users = userRepository.findAll();

        Map<Long, int[]> statsByUserId = new HashMap<>();
        for (Object[] row : playerGameRecordRepository.aggregateStatsByUserId()) {
            Long userId = ((Number) row[0]).longValue();
            int gamesPlayed = ((Number) row[1]).intValue();
            int gamesWon = row[2] == null ? 0 : ((Number) row[2]).intValue();
            statsByUserId.put(userId, new int[]{gamesPlayed, gamesWon});
        }

        List<LeaderboardEntryDTO> entries = new ArrayList<>();
        for (User user : users) {
            int[] stats = statsByUserId.getOrDefault(user.getId(), new int[]{0, 0});
            int gamesPlayed = stats[0];
            int gamesWon = stats[1];
            double winRate = gamesPlayed == 0
                    ? 0.0
                    : Math.round((gamesWon * 1000.0) / gamesPlayed) / 10.0;

            entries.add(new LeaderboardEntryDTO(0, user.getUsername(), gamesPlayed, gamesWon, winRate));
        }

        entries.sort(Comparator.comparingInt(LeaderboardEntryDTO::getGamesWon).reversed()
                .thenComparing(Comparator.comparingDouble(LeaderboardEntryDTO::getWinRate).reversed())
                .thenComparing(Comparator.comparingInt(LeaderboardEntryDTO::getGamesPlayed).reversed())
                .thenComparing(LeaderboardEntryDTO::getUsername));

        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).setRank(i + 1);
        }

        return entries;
    }

    @Transactional(readOnly = true)
    public List<RecentMatchDTO> getRecentMatches() {
        return gameResultRepository.findTop20ByOrderByFinishedAtDesc()
                .stream()
                .map(RecentMatchDTO::fromEntity)
                .collect(Collectors.toList());
    }
}
