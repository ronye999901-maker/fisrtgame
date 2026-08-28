package com.werewolf.game;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.werewolf.game.auth.dto.AuthResponse;
import com.werewolf.game.auth.dto.RegisterRequest;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.auth.service.AuthService;
import com.werewolf.game.room.dto.CreateRoomRequest;
import com.werewolf.game.room.model.RoomStatus;
import com.werewolf.game.room.repository.GameRoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RoomControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRoomRepository roomRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void cleanDatabase() {
        roomRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String getAuthToken(String username, String email) {
        AuthResponse res = authService.register(new RegisterRequest(username, email, "password123"));
        return res.getToken();
    }

    @Test
    @DisplayName("POST /api/rooms should create room and assign creator as host")
    void testCreateRoom() throws Exception {
        String token = getAuthToken("hostUser", "host@example.com");

        CreateRoomRequest request = new CreateRoomRequest(5, 10);

        mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roomCode").isString())
                .andExpect(jsonPath("$.data.hostUsername").value("hostUser"))
                .andExpect(jsonPath("$.data.currentPlayers").value(1))
                .andExpect(jsonPath("$.data.status").value("WAITING"))
                .andExpect(jsonPath("$.data.players[0].username").value("hostUser"))
                .andExpect(jsonPath("$.data.players[0].host").value(true));
    }

    @Test
    @DisplayName("POST /api/rooms/{code}/join should add player to room")
    void testJoinRoom() throws Exception {
        String hostToken = getAuthToken("host1", "host1@example.com");
        String playerToken = getAuthToken("player2", "player2@example.com");

        MvcResult result = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRoomRequest(5, 10))))
                .andExpect(status().isCreated())
                .andReturn();

        String roomCode = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("roomCode").asText();

        mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.currentPlayers").value(2))
                .andExpect(jsonPath("$.data.players[1].username").value("player2"))
                .andExpect(jsonPath("$.data.players[1].host").value(false));
    }

    @Test
    @DisplayName("POST /api/rooms/{code}/join should fail when room is full")
    void testJoinRoomWhenFull() throws Exception {
        String token1 = getAuthToken("user1", "user1@example.com");
        String token2 = getAuthToken("user2", "user2@example.com");
        String token3 = getAuthToken("user3", "user3@example.com");

        // Create room with maxPlayers = 2 (min = 2, max = 2 for test via constructor or request)
        CreateRoomRequest request = new CreateRoomRequest(4, 4);
        request.setMinPlayers(4);
        request.setMaxPlayers(4);

        MvcResult result = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRoomRequest(4, 4))))
                .andExpect(status().isCreated())
                .andReturn();

        String roomCode = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("roomCode").asText();

        // Join second, third, fourth
        mockMvc.perform(post("/api/rooms/" + roomCode + "/join").header("Authorization", "Bearer " + token2)).andExpect(status().isOk());
        mockMvc.perform(post("/api/rooms/" + roomCode + "/join").header("Authorization", "Bearer " + token3)).andExpect(status().isOk());
        String token4 = getAuthToken("user4", "user4@example.com");
        mockMvc.perform(post("/api/rooms/" + roomCode + "/join").header("Authorization", "Bearer " + token4)).andExpect(status().isOk());

        // 5th player should fail
        String token5 = getAuthToken("user5", "user5@example.com");
        mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                        .header("Authorization", "Bearer " + token5))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /api/rooms/{code}/start by non-host should fail")
    void testStartRoomNonHost() throws Exception {
        String hostToken = getAuthToken("realHost", "realhost@example.com");
        String playerToken = getAuthToken("regularPlayer", "regular@example.com");

        MvcResult result = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRoomRequest(4, 8))))
                .andExpect(status().isCreated())
                .andReturn();

        String roomCode = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("roomCode").asText();

        mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                .header("Authorization", "Bearer " + playerToken));

        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /api/rooms/{code}/start should succeed when host starts with enough players")
    void testStartRoomSuccess() throws Exception {
        String hostToken = getAuthToken("hostStart", "hoststart@example.com");
        MvcResult result = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRoomRequest(4, 6))))
                .andExpect(status().isCreated())
                .andReturn();

        String roomCode = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("roomCode").asText();

        // Add 3 more players so total is 4 (minPlayers = 4)
        for (int i = 2; i <= 4; i++) {
            String pToken = getAuthToken("p" + i, "p" + i + "@example.com");
            mockMvc.perform(post("/api/rooms/" + roomCode + "/join").header("Authorization", "Bearer " + pToken))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_GAME"));
    }
}
