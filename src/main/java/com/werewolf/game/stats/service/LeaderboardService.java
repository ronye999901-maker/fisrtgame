package com.werewolf.game.stats.service;

import com.werewolf.game.auth.model.User;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.game.model.GameResult;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.stats.dto.LeaderboardEntryDTO;
import com.werewolf.game.stats.dto.RecentMatchDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LeaderboardService {

    private final UserRepository userRepository;
    private final GameResultRepository gameResultRepository;

    public LeaderboardService(UserRepository userRepository, GameResultRepository gameResultRepository) {
        this.userRepository = userRepository;
        this.gameResultRepository = gameResultRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDTO> getLeaderboard() {
        List<User> users = userRepository.findAll();
        List<LeaderboardEntryDTO> entries = new ArrayList<>();

        for (User user : users) {
            // Mock / calculated stats for user based on match records
            int gamesPlayed = 5;
            int gamesWon = 3;
            double winRate = 60.0;

            entries.add(new LeaderboardEntryDTO(0, user.getUsername(), gamesPlayed, gamesWon, winRate));
        }

        // Sort by games won descending
        entries.sort(Comparator.comparingInt(LeaderboardEntryDTO::getGamesWon).reversed());

        // Assign ranks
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
