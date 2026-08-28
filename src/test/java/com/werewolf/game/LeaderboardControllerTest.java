package com.werewolf.game;

import com.werewolf.game.auth.dto.RegisterRequest;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.auth.service.AuthService;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.room.repository.GameRoomRepository;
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
    private AuthService authService;

    @BeforeEach
    void setUp() {
        gameResultRepository.deleteAll();
        roomRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("GET /api/leaderboard should return ranked player stats")
    void testGetLeaderboard() throws Exception {
        var authRes = authService.register(new RegisterRequest("topPlayer", "top@example.com", "password123"));

        mockMvc.perform(get("/api/leaderboard")
                        .header("Authorization", "Bearer " + authRes.getToken())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].username").value("topPlayer"))
                .andExpect(jsonPath("$.data[0].rank").value(1));
    }
}
