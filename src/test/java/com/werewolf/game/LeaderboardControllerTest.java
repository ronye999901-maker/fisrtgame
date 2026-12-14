package com.werewolf.game;

import com.werewolf.game.auth.dto.RegisterRequest;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.auth.service.AuthService;
import com.werewolf.game.game.dto.GameStateDTO;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.game.repository.PlayerGameRecordRepository;
import com.werewolf.game.game.role.Role;
import com.werewolf.game.game.service.GameEngineService;
import com.werewolf.game.room.dto.CreateRoomRequest;
import com.werewolf.game.room.repository.GameRoomRepository;
import com.werewolf.game.room.service.RoomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class LeaderboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRoomRepository roomRepository;

    @Autowired
    private GameResultRepository gameResultRepository;

    @Autowired
    private PlayerGameRecordRepository playerGameRecordRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private RoomService roomService;

    @Autowired
    private GameEngineService gameEngineService;

    @BeforeEach
    void setUp() {
        playerGameRecordRepository.deleteAll();
        gameResultRepository.deleteAll();
        roomRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("GET /api/leaderboard should return ranked player stats with zero defaults before games")
    void testGetLeaderboard() throws Exception {
        var authRes = authService.register(new RegisterRequest("topPlayer", "top@example.com", "password123"));

        mockMvc.perform(get("/api/leaderboard")
                        .header("Authorization", "Bearer " + authRes.getToken())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].username").value("topPlayer"))
                .andExpect(jsonPath("$.data[0].gamesPlayed").value(0))
                .andExpect(jsonPath("$.data[0].gamesWon").value(0))
                .andExpect(jsonPath("$.data[0].rank").value(1));
    }

    @Test
    @DisplayName("GET /api/leaderboard should reflect real wins and match counts after a game finishes")
    void testLeaderboardReflectsCompletedMatch() throws Exception {
        var hostAuth = authService.register(new RegisterRequest("p1", "p1@example.com", "password123"));
        for (int i = 2; i <= 4; i++) {
            authService.register(new RegisterRequest("p" + i, "p" + i + "@example.com", "password123"));
        }

        String roomCode = roomService.createRoom("p1", new CreateRoomRequest(4, 4)).getRoomCode();
        for (int i = 2; i <= 4; i++) {
            roomService.joinRoom(roomCode, "p" + i);
        }

        gameEngineService.initializeGame(roomCode, "p1");
        gameEngineService.resolveNightPhase(roomCode);
        gameEngineService.startDayVoting(roomCode);

        Long werewolfId = null;
        String werewolfUsername = null;
        for (int i = 1; i <= 4; i++) {
            GameStateDTO s = gameEngineService.getGameState(roomCode, "p" + i);
            if (s.getMyInfo().getRole() == Role.WEREWOLF) {
                werewolfId = s.getMyInfo().getUserId();
                werewolfUsername = "p" + i;
            }
        }

        for (int i = 1; i <= 4; i++) {
            String u = "p" + i;
            if (!u.equals(werewolfUsername)) {
                gameEngineService.processDayVote(roomCode, u, werewolfId);
            }
        }
        gameEngineService.resolveDayVoting(roomCode);

        mockMvc.perform(get("/api/leaderboard")
                        .header("Authorization", "Bearer " + hostAuth.getToken())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4))
                .andExpect(jsonPath("$.data[0].gamesPlayed").value(1))
                .andExpect(jsonPath("$.data[0].gamesWon").value(1))
                .andExpect(jsonPath("$.data[0].winRate").value(100.0))
                .andExpect(jsonPath("$.data[3].username").value(werewolfUsername))
                .andExpect(jsonPath("$.data[3].gamesPlayed").value(1))
                .andExpect(jsonPath("$.data[3].gamesWon").value(0))
                .andExpect(jsonPath("$.data[3].winRate").value(0.0));
    }
}
