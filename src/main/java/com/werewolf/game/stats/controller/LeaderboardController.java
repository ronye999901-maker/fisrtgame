package com.werewolf.game.stats.controller;

import com.werewolf.game.common.response.ApiResponse;
import com.werewolf.game.stats.dto.LeaderboardEntryDTO;
import com.werewolf.game.stats.dto.RecentMatchDTO;
import com.werewolf.game.stats.service.LeaderboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<LeaderboardEntryDTO>>> getLeaderboard() {
        List<LeaderboardEntryDTO> leaderboard = leaderboardService.getLeaderboard();
        return ResponseEntity.ok(ApiResponse.success("Leaderboard retrieved successfully", leaderboard));
    }

    @GetMapping("/recent-matches")
    public ResponseEntity<ApiResponse<List<RecentMatchDTO>>> getRecentMatches() {
        List<RecentMatchDTO> matches = leaderboardService.getRecentMatches();
        return ResponseEntity.ok(ApiResponse.success("Recent matches retrieved successfully", matches));
    }
}
