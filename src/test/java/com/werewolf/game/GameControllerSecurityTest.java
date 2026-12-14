package com.werewolf.game;

import com.werewolf.game.auth.dto.RegisterRequest;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.auth.service.AuthService;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.game.repository.PlayerGameRecordRepository;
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
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GameControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private RoomService roomService;

    @Autowired
    private GameEngineService gameEngineService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRoomRepository roomRepository;

    @Autowired
    private GameResultRepository gameResultRepository;

    @Autowired
    private PlayerGameRecordRepository playerGameRecordRepository;

    @BeforeEach
    void setUp() {
        playerGameRecordRepository.deleteAll();
        gameResultRepository.deleteAll();
        roomRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Non-participants cannot read game state and non-hosts cannot force-advance phases")
    void testGameAuthorizationChecks() throws Exception {
        String hostToken = authService.register(new RegisterRequest("hostSec", "hostsec@example.com", "password123")).getToken();
        String player2Token = authService.register(new RegisterRequest("player2Sec", "p2sec@example.com", "password123")).getToken();
        authService.register(new RegisterRequest("player3Sec", "p3sec@example.com", "password123"));
        authService.register(new RegisterRequest("player4Sec", "p4sec@example.com", "password123"));
        String outsiderToken = authService.register(new RegisterRequest("outsider", "outsider@example.com", "password123")).getToken();

        String roomCode = roomService.createRoom("hostSec", new CreateRoomRequest(4, 4)).getRoomCode();
        roomService.joinRoom(roomCode, "player2Sec");
        roomService.joinRoom(roomCode, "player3Sec");
        roomService.joinRoom(roomCode, "player4Sec");
        gameEngineService.initializeGame(roomCode, "hostSec");

        // Outsider cannot view game state
        mockMvc.perform(get("/api/games/" + roomCode)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // Non-host participant cannot manually resolve night
        mockMvc.perform(post("/api/games/" + roomCode + "/night/resolve")
                        .header("Authorization", "Bearer " + player2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // Host can resolve night, then non-host cannot start voting
        mockMvc.perform(post("/api/games/" + roomCode + "/night/resolve")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/games/" + roomCode + "/day/start-voting")
                        .header("Authorization", "Bearer " + player2Token))
                .andExpect(status().isForbidden());
    }
}
